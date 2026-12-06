class_name MoveValidator
extends RefCounted
## Validates Water Sort pouring rules and generates legal moves.


## Checks whether pouring from `from_idx` into `to_idx` is legal.
## Returns {"valid": bool, "reason": String, "color_id": int, "amount": int}.
static func can_pour(state: PuzzleState, from_idx: int, to_idx: int) -> Dictionary:
	if state == null:
		return {"valid": false, "reason": "invalid_state", "color_id": -1, "amount": 0}
	var count := state.bottles.size()
	if from_idx < 0 or from_idx >= count or to_idx < 0 or to_idx >= count:
		return {"valid": false, "reason": "out_of_bounds", "color_id": -1, "amount": 0}
	if from_idx == to_idx:
		return {"valid": false, "reason": "same_bottle", "color_id": -1, "amount": 0}

	var src := state.bottles[from_idx]
	var dst := state.bottles[to_idx]

	if src.is_empty():
		return {"valid": false, "reason": "source_empty", "color_id": -1, "amount": 0}
	if dst.is_full():
		return {"valid": false, "reason": "target_full", "color_id": -1, "amount": 0}

	var color_id := src.top_color()
	if not dst.can_accept(color_id):
		return {"valid": false, "reason": "color_mismatch", "color_id": color_id, "amount": 0}

	var group_count := src.top_group_count()
	var transfer_amount := mini(group_count, dst.free_space())
	if transfer_amount <= 0:
		return {"valid": false, "reason": "no_space", "color_id": color_id, "amount": 0}

	return {
		"valid": true,
		"reason": "ok",
		"color_id": color_id,
		"amount": transfer_amount,
	}


## Generates all legal moves (from_idx, to_idx).
## When `prune_redundant` is true, avoids pointless moves (e.g. uniform bottle into empty bottle,
## pouring from already completed bottles, or pouring into multiple identical empty bottles).
static func get_valid_moves(state: PuzzleState, prune_redundant: bool = false) -> Array[Vector2i]:
	var moves: Array[Vector2i] = []
	if state == null:
		return moves

	var count := state.bottles.size()
	var first_empty_idx := -1
	if prune_redundant:
		for i in range(count):
			if state.bottles[i].is_empty():
				first_empty_idx = i
				break

	for i in range(count):
		var src := state.bottles[i]
		if src.is_empty():
			continue
		if prune_redundant and src.is_completed():
			continue

		for j in range(count):
			if i == j:
				continue
			var dst := state.bottles[j]
			if prune_redundant and dst.is_empty():
				# Skip pouring a uniform bottle into an empty bottle (pure permutation).
				if src.is_uniform():
					continue
				# Only pour into the first empty bottle to avoid symmetric branches.
				if j != first_empty_idx:
					continue

			var check := can_pour(state, i, j)
			if check["valid"]:
				moves.append(Vector2i(i, j))

	return moves


## Returns true if the puzzle has no legal non-trivial moves left and is not won.
static func is_deadlocked(state: PuzzleState) -> bool:
	if state == null or state.is_won():
		return false
	return get_valid_moves(state, true).is_empty()
