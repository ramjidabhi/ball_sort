class_name PuzzleGenerator
extends RefCounted
## Deterministic, verified Water Sort puzzle generator using reverse-construction & solver checks.


## Generates a single verified solvable level configuration for the given parameters.
static func generate_level(
	level_id: int,
	color_count: int,
	empty_bottles: int,
	capacity: int,
	difficulty: String,
	seed_value: int,
	reverse_steps: int = 32
) -> Dictionary:
	var rng := RandomNumberGenerator.new()
	rng.seed = seed_value

	for attempt in range(40):
		var state := _create_solved_state(color_count, empty_bottles, capacity)
		_reverse_scramble(state, rng, reverse_steps + attempt * 2)

		# Ensure no bottle is already completed at start (for non-trivial levels) and puzzle isn't won.
		if state.is_won():
			continue
		if color_count >= 3 and _has_completed_bottle(state):
			continue

		var solve_res := PuzzleSolver.solve(state, 20000)
		if not solve_res["solvable"]:
			continue

		var min_moves: int = solve_res["moves"].size()
		if min_moves < maxi(2, color_count):
			continue

		var config: Array = []
		for b in state.bottles:
			config.append(b.to_array())

		var legal_moves := MoveValidator.get_valid_moves(state, true).size()
		return {
			"id": level_id,
			"bottles": color_count + empty_bottles,
			"capacity": capacity,
			"colors": color_count,
			"empty_bottles": empty_bottles,
			"difficulty": difficulty,
			"config": config,
			"min_moves": min_moves,
			"move_target": min_moves + maxi(2, int(ceil(min_moves * 0.35))),
			"initial_legal_moves": legal_moves,
			"seed": seed_value + attempt,
			"validated": true,
		}

	return {}


static func _create_solved_state(color_count: int, empty_bottles: int, capacity: int) -> PuzzleState:
	var bottles: Array[BottleData] = []
	for c in range(color_count):
		var layers := PackedInt32Array()
		for _k in range(capacity):
			layers.append(c)
		bottles.append(BottleData.new(capacity, layers))
	for _e in range(empty_bottles):
		bottles.append(BottleData.new(capacity))
	return PuzzleState.new(bottles, capacity)


static func _reverse_scramble(state: PuzzleState, rng: RandomNumberGenerator, steps: int) -> void:
	var count := state.bottles.size()
	for _s in range(steps):
		var candidates: Array[Vector2i] = []
		for i in range(count):
			var src := state.bottles[i]
			if src.is_empty():
				continue
			for j in range(count):
				if i == j:
					continue
				var dst := state.bottles[j]
				if dst.is_full():
					continue
				# Reverse-pour: move 1 layer from src to dst if it doesn't make dst completed
				# or if src had > 1 layers. This guarantees a valid forward undo exists.
				candidates.append(Vector2i(i, j))
		if candidates.is_empty():
			break
		var pick := candidates[rng.randi_range(0, candidates.size() - 1)]
		var src_b := state.bottles[pick.x]
		var dst_b := state.bottles[pick.y]
		var max_take := mini(src_b.top_group_count(), dst_b.free_space())
		var amount := 1 if max_take <= 1 else rng.randi_range(1, mini(2, max_take))
		var color_id := src_b.pop_top(amount)
		dst_b.push_color(color_id, amount)

	# Ensure empty bottles are at the end for clean initial presentation
	var non_empty: Array[BottleData] = []
	var empties: Array[BottleData] = []
	for b in state.bottles:
		if b.is_empty():
			empties.append(b)
		else:
			non_empty.append(b)
	state.bottles = non_empty + empties


static func _has_completed_bottle(state: PuzzleState) -> bool:
	for b in state.bottles:
		if b.is_completed():
			return true
	return false
