class_name LevelValidator
extends RefCounted
## Validates structural integrity and solvability of Color Flow level definitions.


## Validates a single level dictionary.
## When `check_solvable` is true, runs PuzzleSolver to confirm a valid solution exists.
static func validate_level(level_data: Dictionary, check_solvable: bool = true, max_states: int = 30000) -> Dictionary:
	var errors: Array[String] = []
	var level_id := int(level_data.get("id", -1))
	var bottle_count := int(level_data.get("bottles", 0))
	var capacity := int(level_data.get("capacity", 4))
	var color_count := int(level_data.get("colors", 0))
	var config: Array = level_data.get("config", [])

	if level_id < 1:
		errors.append("Invalid level id: %d" % level_id)
	if capacity < 2:
		errors.append("Invalid capacity: %d" % capacity)
	if config.size() != bottle_count:
		errors.append("Bottle count mismatch: expected %d, got %d" % [bottle_count, config.size()])

	var color_counts: Dictionary = {}
	for i in range(config.size()):
		var raw_bottle = config[i]
		if not (raw_bottle is Array):
			errors.append("Bottle %d is not an Array" % i)
			continue
		if raw_bottle.size() > capacity:
			errors.append("Bottle %d exceeds capacity %d" % [i, capacity])
		for c in raw_bottle:
			var cid := int(c)
			color_counts[cid] = int(color_counts.get(cid, 0)) + 1

	if color_counts.size() != color_count:
		errors.append("Color count mismatch: expected %d, got %d" % [color_count, color_counts.size()])

	for cid in color_counts.keys():
		if int(color_counts[cid]) != capacity:
			errors.append("Color %d has %d layers (expected %d)" % [cid, color_counts[cid], capacity])

	if not errors.is_empty():
		return {"valid": false, "errors": errors, "solvable": false, "min_moves": 0}

	var state := PuzzleState.from_config(config, capacity)
	if state.is_won():
		errors.append("Level %d is already solved at start" % level_id)
		return {"valid": false, "errors": errors, "solvable": false, "min_moves": 0}

	if not check_solvable:
		return {"valid": true, "errors": [], "solvable": true, "min_moves": int(level_data.get("min_moves", 0))}

	var solve_res := PuzzleSolver.solve(state, max_states)
	if not solve_res["solvable"]:
		errors.append("Level %d could not be solved within %d states" % [level_id, max_states])
		return {"valid": false, "errors": errors, "solvable": false, "min_moves": 0}

	return {
		"valid": true,
		"errors": [],
		"solvable": true,
		"min_moves": solve_res["moves"].size(),
	}
