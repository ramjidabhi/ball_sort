class_name HintEngine
extends RefCounted
## Provides fast, bounded move hints for the active puzzle state.

const ON_DEVICE_MAX_STATES := 4000


## Returns {"found": bool, "from_idx": int, "to_idx": int, "exact": bool}.
static func get_hint(state: PuzzleState) -> Dictionary:
	if state == null or state.is_won():
		return {"found": false, "from_idx": -1, "to_idx": -1, "exact": false}

	var result := PuzzleSolver.solve(state, ON_DEVICE_MAX_STATES)
	if result["solvable"] and not result["moves"].is_empty():
		var mv: Vector2i = result["moves"][0]
		return {"found": true, "from_idx": mv.x, "to_idx": mv.y, "exact": true}

	# Fallback to best heuristic legal move if search budget was reached on a deep puzzle.
	var valid_moves := MoveValidator.get_valid_moves(state, true)
	if valid_moves.is_empty():
		valid_moves = MoveValidator.get_valid_moves(state, false)
	if valid_moves.is_empty():
		return {"found": false, "from_idx": -1, "to_idx": -1, "exact": false}

	var best_move := valid_moves[0]
	var best_score := -999999
	for mv in valid_moves:
		var candidate := state.duplicate_state()
		MoveExecutor.execute_move(candidate, mv.x, mv.y)
		var score := _evaluate_move(state, candidate, mv)
		if score > best_score:
			best_score = score
			best_move = mv

	return {"found": true, "from_idx": best_move.x, "to_idx": best_move.y, "exact": false}


static func _evaluate_move(before: PuzzleState, after: PuzzleState, mv: Vector2i) -> int:
	var score := 0
	var dst_after := after.bottles[mv.y]
	var src_after := after.bottles[mv.x]
	if dst_after.is_completed():
		score += 50
	if src_after.is_empty():
		score += 20
	if not dst_after.is_empty() and dst_after.is_uniform():
		score += 15
	if before.bottles[mv.y].is_empty():
		score -= 5
	return score
