class_name MoveExecutor
extends RefCounted
## Executes validated liquid pour moves on a PuzzleState.


## Attempts to pour from `from_idx` into `to_idx`.
## Mutates `state` only when the move is valid.
static func execute_move(state: PuzzleState, from_idx: int, to_idx: int) -> Dictionary:
	var check := MoveValidator.can_pour(state, from_idx, to_idx)
	if not check["valid"]:
		return {
			"success": false,
			"from_idx": from_idx,
			"to_idx": to_idx,
			"color_id": check["color_id"],
			"amount": 0,
			"reason": check["reason"],
		}

	var color_id: int = check["color_id"]
	var amount: int = check["amount"]
	var src := state.bottles[from_idx]
	var dst := state.bottles[to_idx]

	src.pop_top(amount)
	dst.push_color(color_id, amount)
	state.move_count += 1

	return {
		"success": true,
		"from_idx": from_idx,
		"to_idx": to_idx,
		"color_id": color_id,
		"amount": amount,
		"reason": "ok",
	}
