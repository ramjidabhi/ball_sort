class_name PuzzleSolver
extends RefCounted
## Bounded heuristic/BFS Water Sort solver with canonical duplicate-state detection.

const DEFAULT_MAX_STATES := 25000


## Solves `initial_state` within `max_states` explored nodes.
## Returns {"solvable": bool, "moves": Array[Vector2i], "states_explored": int, "limit_reached": bool}.
static func solve(initial_state: PuzzleState, max_states: int = DEFAULT_MAX_STATES) -> Dictionary:
	if initial_state == null:
		return {"solvable": false, "moves": [], "states_explored": 0, "limit_reached": false}

	if initial_state.is_won():
		return {"solvable": true, "moves": [], "states_explored": 1, "limit_reached": false}

	# Priority-bucketed best-first search (0..64 buckets) for fast, low-allocation solving in GDScript.
	var visited: Dictionary = {}
	var start_key := initial_state.canonical_key()
	visited[start_key] = true

	var nodes: Array[Dictionary] = [{
		"state": initial_state.duplicate_state(),
		"parent": -1,
		"move": Vector2i(-1, -1),
		"depth": 0,
		"score": _heuristic_score(initial_state),
	}]

	var buckets: Array[Array] = []
	buckets.resize(128)
	for i in range(128):
		buckets[i] = []
	buckets[_bucket_index(nodes[0]["score"])].append(0)

	var states_explored := 0
	var max_bucket := 127

	while states_explored < max_states:
		var current_idx := -1
		for b in range(max_bucket, -1, -1):
			if not buckets[b].is_empty():
				current_idx = buckets[b].pop_back()
				break
		if current_idx == -1:
			break

		states_explored += 1
		var current_node: Dictionary = nodes[current_idx]
		var current_state: PuzzleState = current_node["state"]
		var depth: int = current_node["depth"]

		var moves := MoveValidator.get_valid_moves(current_state, true)
		for mv in moves:
			var next_state := current_state.duplicate_state()
			var res := MoveExecutor.execute_move(next_state, mv.x, mv.y)
			if not res["success"]:
				continue

			if next_state.is_won():
				var path := _reconstruct_path(nodes, current_idx, mv)
				return {
					"solvable": true,
					"moves": path,
					"states_explored": states_explored,
					"limit_reached": false,
				}

			var key := next_state.canonical_key()
			if visited.has(key):
				continue
			visited[key] = true

			var score := _heuristic_score(next_state) - depth
			var new_idx := nodes.size()
			nodes.append({
				"state": next_state,
				"parent": current_idx,
				"move": mv,
				"depth": depth + 1,
				"score": score,
			})
			buckets[_bucket_index(score)].append(new_idx)

	return {
		"solvable": false,
		"moves": [],
		"states_explored": states_explored,
		"limit_reached": states_explored >= max_states,
	}


static func _reconstruct_path(nodes: Array[Dictionary], last_idx: int, final_move: Vector2i) -> Array[Vector2i]:
	var path: Array[Vector2i] = [final_move]
	var idx := last_idx
	while idx > 0:
		var node: Dictionary = nodes[idx]
		path.append(node["move"])
		idx = node["parent"]
	path.reverse()
	return path


static func _heuristic_score(state: PuzzleState) -> int:
	var score := 64
	for b in state.bottles:
		if b.is_empty():
			score += 4
		elif b.is_completed():
			score += 14
		elif b.is_uniform():
			score += b.layers.size() * 2
		else:
			# Reward contiguous same-color runs from bottom
			var run := 1
			for i in range(1, b.layers.size()):
				if b.layers[i] == b.layers[i - 1]:
					run += 1
				else:
					score -= 2
			score += run
	return score


static func _bucket_index(score: int) -> int:
	return clampi(score, 0, 127)
