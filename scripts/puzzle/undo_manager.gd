class_name UndoManager
extends RefCounted
## Tracks move history for deterministic undo without duplicating full states per move.

var _history: Array[Dictionary] = []


## Records a completed move.
func record_move(from_idx: int, to_idx: int, color_id: int, amount: int) -> void:
	_history.append({
		"from_idx": from_idx,
		"to_idx": to_idx,
		"color_id": color_id,
		"amount": amount,
	})


## Returns true if at least one move can be undone.
func can_undo() -> bool:
	return not _history.is_empty()


## Returns the number of recorded moves.
func count() -> int:
	return _history.size()


## Reverts the most recent move on `state` and returns the undone move info.
func undo(state: PuzzleState) -> Dictionary:
	if _history.is_empty() or state == null:
		return {"success": false}

	var last: Dictionary = _history.pop_back()
	var from_idx: int = int(last["from_idx"])
	var to_idx: int = int(last["to_idx"])
	var color_id: int = int(last["color_id"])
	var amount: int = int(last["amount"])

	state.bottles[to_idx].pop_top(amount)
	state.bottles[from_idx].push_color(color_id, amount)
	state.move_count = maxi(0, state.move_count - 1)

	return {
		"success": true,
		"from_idx": from_idx,
		"to_idx": to_idx,
		"color_id": color_id,
		"amount": amount,
	}


## Clears all recorded history.
func clear() -> void:
	_history.clear()


## Serializes undo history to an Array for save persistence.
func serialize() -> Array[Dictionary]:
	return _history.duplicate(true)


## Restores undo history from a saved Array.
func deserialize(raw_history: Array) -> void:
	_history.clear()
	for entry in raw_history:
		if entry is Dictionary:
			_history.append({
				"from_idx": int(entry.get("from_idx", 0)),
				"to_idx": int(entry.get("to_idx", 0)),
				"color_id": int(entry.get("color_id", 0)),
				"amount": int(entry.get("amount", 1)),
			})
