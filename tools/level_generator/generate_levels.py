#!/usr/bin/env python3
"""
Deterministic, verified 1,000-level generator and solver for Color Flow.
Generates levels 1..1000 across 7 difficulty tiers using reverse-construction
and verifies solvability via bounded A*/best-first search with canonical state hashing.
"""

import heapq
import json
import math
import os
import random
import sys
from typing import Dict, List, Optional, Tuple

OUT_PATH = os.path.join(
    os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__)))),
    "resources",
    "levels",
    "levels.json",
)


def top_group_count(bottle: Tuple[int, ...]) -> int:
    if not bottle:
        return 0
    top = bottle[-1]
    cnt = 0
    for c in reversed(bottle):
        if c == top:
            cnt += 1
        else:
            break
    return cnt


def is_uniform(bottle: Tuple[int, ...]) -> bool:
    if len(bottle) <= 1:
        return True
    first = bottle[0]
    return all(c == first for c in bottle[1:])


def is_completed(bottle: Tuple[int, ...], capacity: int) -> bool:
    return len(bottle) == capacity and is_uniform(bottle)


def is_won(state: Tuple[Tuple[int, ...], ...], capacity: int) -> bool:
    has_liquid = False
    for b in state:
        if b:
            has_liquid = True
            if not is_completed(b, capacity):
                return False
    return has_liquid


def canonical_key(state: Tuple[Tuple[int, ...], ...]) -> Tuple[Tuple[int, ...], ...]:
    return tuple(sorted(state))


def valid_moves(state: Tuple[Tuple[int, ...], ...], capacity: int, prune: bool = True) -> List[Tuple[int, int, int]]:
    moves: List[Tuple[int, int, int]] = []
    n = len(state)
    first_empty = -1
    if prune:
        for idx, b in enumerate(state):
            if not b:
                first_empty = idx
                break

    for i in range(n):
        src = state[i]
        if not src:
            continue
        if prune and is_completed(src, capacity):
            continue
        top = src[-1]
        grp = top_group_count(src)
        src_uniform = is_uniform(src)
        for j in range(n):
            if i == j:
                continue
            dst = state[j]
            if len(dst) >= capacity:
                continue
            if not dst:
                if prune:
                    if src_uniform:
                        continue
                    if j != first_empty:
                        continue
            elif dst[-1] != top:
                continue
            amt = min(grp, capacity - len(dst))
            if amt > 0:
                moves.append((i, j, amt))
    return moves


def heuristic(state: Tuple[Tuple[int, ...], ...], capacity: int) -> int:
    h = 0
    for b in state:
        if not b:
            continue
        if is_completed(b, capacity):
            continue
        # Count color transitions inside bottle
        transitions = 0
        for k in range(1, len(b)):
            if b[k] != b[k - 1]:
                transitions += 1
        h += transitions * 2 + 1
    return h


def solve_puzzle(
    initial: List[List[int]], capacity: int, max_states: int = 35000
) -> Tuple[bool, int, int]:
    """
    Returns (solvable, min_moves, states_explored).
    Uses A*-style best-first search with canonical duplicate-state pruning.
    """
    start = tuple(tuple(b) for b in initial)
    if is_won(start, capacity):
        return True, 0, 1

    visited = {canonical_key(start)}
    heap: List[Tuple[int, int, int, Tuple[Tuple[int, ...], ...]]] = []
    counter = 0
    heapq.heappush(heap, (heuristic(start, capacity), 0, counter, start))
    explored = 0

    while heap and explored < max_states:
        _, g, _, cur = heapq.heappop(heap)
        explored += 1

        for i, j, amt in valid_moves(cur, capacity, prune=True):
            nxt_list = list(cur)
            src = cur[i]
            dst = cur[j]
            nxt_list[i] = src[:-amt]
            nxt_list[j] = dst + src[-amt:]
            nxt = tuple(nxt_list)

            if is_won(nxt, capacity):
                return True, g + 1, explored

            key = canonical_key(nxt)
            if key in visited:
                continue
            visited.add(key)
            counter += 1
            f = (g + 1) + heuristic(nxt, capacity)
            heapq.heappush(heap, (f, g + 1, counter, nxt))

    return False, 0, explored


def tier_params(level_id: int) -> Tuple[str, int, int, int, int]:
    """
    Returns (difficulty, color_count, empty_bottles, capacity, scramble_steps).
    Smoothly ramps complexity across all 1,000 levels.
    """
    if level_id <= 100:
        # Beginner: gradual tutorial & gentle ramp
        if level_id == 1:
            return ("beginner", 2, 1, 4, 4)
        elif level_id <= 5:
            return ("beginner", 3, 2, 4, 10 + level_id * 2)
        elif level_id <= 25:
            return ("beginner", 3 + (level_id % 2), 2, 4, 16 + level_id // 2)
        elif level_id <= 60:
            return ("beginner", 4, 2, 4, 24 + (level_id - 25) // 2)
        else:
            return ("beginner", 5, 2, 4, 30 + (level_id - 60) // 2)
    elif level_id <= 250:
        colors = 5 if level_id <= 165 else 6
        return ("easy", colors, 2, 4, 34 + (level_id - 100) // 5)
    elif level_id <= 450:
        colors = 6 if level_id <= 340 else 7
        return ("normal", colors, 2, 4, 42 + (level_id - 250) // 6)
    elif level_id <= 650:
        colors = 7 if level_id <= 540 else 8
        return ("medium", colors, 2, 4, 52 + (level_id - 450) // 6)
    elif level_id <= 800:
        if level_id <= 720:
            colors = 8
        elif level_id <= 765:
            colors = 9
        else:
            colors = 10
        return ("hard", colors, 2, 4, 62 + (level_id - 650) // 5)
    elif level_id <= 950:
        colors = 10 if level_id <= 875 else 11
        return ("expert", colors, 2, 4, 72 + (level_id - 800) // 5)
    else:
        colors = 11 if level_id <= 975 else 12
        return ("master", colors, 2, 4, 85 + (level_id - 950) // 2)


def generate_level_config(
    level_id: int,
    difficulty: str,
    colors: int,
    empty_bottles: int,
    capacity: int,
    scramble_steps: int,
    seen_configs: set,
) -> Dict:
    base_seed = 100000 + level_id * 7919

    # Hand-crafted clear tutorial Level 1
    if level_id == 1:
        cfg = [[0, 0, 1, 1], [1, 1, 0, 0], []]
        solvable, min_moves, explored = solve_puzzle(cfg, capacity)
        assert solvable, "Tutorial level 1 must be solvable"
        seen_configs.add(canonical_key(tuple(tuple(b) for b in cfg)))
        return {
            "id": 1,
            "bottles": 3,
            "capacity": capacity,
            "colors": 2,
            "empty_bottles": 1,
            "difficulty": "beginner",
            "config": cfg,
            "min_moves": min_moves,
            "move_target": min_moves + 2,
            "initial_legal_moves": len(valid_moves(tuple(tuple(b) for b in cfg), capacity)),
            "complexity_score": min_moves * 2,
            "tutorial_hint": "Tap a bottle to lift it, then tap a matching color or empty bottle to pour.",
            "seed": base_seed,
            "validated": True,
        }

    for attempt in range(80):
        seed = base_seed + attempt * 31
        rng = random.Random(seed)

        # Start from solved bottles
        bottles: List[List[int]] = [[c] * capacity for c in range(colors)]
        bottles.extend([[] for _ in range(empty_bottles)])
        total_b = len(bottles)

        # Reverse scramble: pour 1-2 layers at a time into non-full bottles
        for _ in range(scramble_steps + attempt * 2):
            non_empty = [idx for idx, b in enumerate(bottles) if b]
            non_full = [idx for idx, b in enumerate(bottles) if len(b) < capacity]
            if not non_empty or not non_full:
                break
            src = rng.choice(non_empty)
            dst_choices = [idx for idx in non_full if idx != src]
            if not dst_choices:
                continue
            dst = rng.choice(dst_choices)
            grp = top_group_count(tuple(bottles[src]))
            space = capacity - len(bottles[dst])
            max_amt = min(grp, space)
            amt = 1 if max_amt <= 1 else rng.randint(1, min(2, max_amt))
            moved = bottles[src][-amt:]
            del bottles[src][-amt:]
            bottles[dst].extend(moved)

        # Normalize empty bottles to the end
        filled = [b for b in bottles if b]
        empties = [[] for _ in range(total_b - len(filled))]
        cfg = filled + empties

        # Reject if any bottle is already completed at start (for >=3 colors) or already won
        state_t = tuple(tuple(b) for b in cfg)
        if is_won(state_t, capacity):
            continue
        if colors >= 3 and any(is_completed(b, capacity) for b in state_t):
            continue

        ckey = canonical_key(state_t)
        if ckey in seen_configs:
            continue

        solvable, min_moves, explored = solve_puzzle(cfg, capacity, max_states=30000)
        if not solvable:
            continue
        if min_moves < max(3, colors):
            continue

        seen_configs.add(ckey)
        legal_cnt = len(valid_moves(state_t, capacity, prune=True))
        complexity_score = round(min_moves * 1.5 + math.log2(max(2, explored)) * 3.0, 2)

        entry = {
            "id": level_id,
            "bottles": len(cfg),
            "capacity": capacity,
            "colors": colors,
            "empty_bottles": empty_bottles,
            "difficulty": difficulty,
            "config": cfg,
            "min_moves": min_moves,
            "move_target": min_moves + max(2, int(math.ceil(min_moves * 0.35))),
            "initial_legal_moves": legal_cnt,
            "complexity_score": complexity_score,
            "seed": seed,
            "validated": True,
        }
        if level_id == 2:
            entry["tutorial_hint"] = "Only matching colors or empty bottles can receive liquid."
        elif level_id == 3:
            entry["tutorial_hint"] = "All contiguous top layers of the same color pour together."
        elif level_id % 50 == 0:
            entry["challenge"] = "beat_target_moves"

        return entry

    raise RuntimeError(f"Failed to generate valid solvable level {level_id} ({difficulty}, colors={colors})")


def main() -> int:
    os.makedirs(os.path.dirname(OUT_PATH), exist_ok=True)
    seen_configs = set()
    levels: List[Dict] = []

    for level_id in range(1, 1001):
        diff, colors, empties, cap, steps = tier_params(level_id)
        lvl = generate_level_config(level_id, diff, colors, empties, cap, steps, seen_configs)
        levels.append(lvl)
        if level_id % 100 == 0:
            print(f"Generated & verified {level_id}/1000 levels (last: {diff}, colors={colors}, min_moves={lvl['min_moves']})")

    payload = {
        "schema_version": 1,
        "total_levels": len(levels),
        "levels": levels,
    }
    with open(OUT_PATH, "w", encoding="utf-8") as f:
        json.dump(payload, f, separators=(",", ":"))

    print(f"Successfully wrote {len(levels)} verified levels to {OUT_PATH}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
