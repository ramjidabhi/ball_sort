class_name TestPuzzleEngine
extends RefCounted
## Unit tests for BottleData, PuzzleState, MoveValidator, MoveExecutor, UndoManager, HintEngine, and PuzzleSolver.

var failures: Array[String] = []


func run_all() -> Array[String]:
	failures.clear()
	_test_bottle_operations()
	_test_valid_and_invalid_pouring()
	_test_contiguous_group_transfer()
	_test_undo_and_restart()
	_test_win_detection()
	_test_solver_and_hint()
	return failures


func _assert(cond: bool, msg: String) -> void:
	if not cond:
		failures.append(msg)


func _test_bottle_operations() -> void:
	var b := BottleData.new(4, PackedInt32Array([0, 0, 1]))
	_assert(not b.is_empty(), "Bottle should not be empty")
	_assert(not b.is_full(), "Bottle with 3/4 layers should not be full")
	_assert(b.free_space() == 1, "Free space should be 1")
	_assert(b.top_color() == 1, "Top color should be 1")
	_assert(b.top_group_count() == 1, "Top group count should be 1")
	_assert(not b.is_uniform(), "Mixed bottle should not be uniform")

	b.pop_top(1)
	_assert(b.top_color() == 0, "Top color after pop should be 0")
	_assert(b.top_group_count() == 2, "Top group count should be 2")
	_assert(b.is_uniform(), "Remaining [0,0] should be uniform")
	b.push_color(0, 2)
	_assert(b.is_completed(), "Full [0,0,0,0] should be completed")


func _test_valid_and_invalid_pouring() -> void:
	var state := PuzzleState.from_config([[0, 1, 1, 1], [1, 0, 0, 0], []], 4)
	# Pouring from 0 (top 1, group 3) into 1 (full) -> invalid
	var c1 := MoveValidator.can_pour(state, 0, 1)
	_assert(not c1["valid"] and c1["reason"] == "target_full", "Target full should be rejected")

	# Pouring from 2 (empty) -> invalid
	var c2 := MoveValidator.can_pour(state, 2, 0)
	_assert(not c2["valid"] and c2["reason"] == "source_empty", "Empty source should be rejected")

	# Pouring from 0 into 2 (empty) -> valid, amount 3
	var c3 := MoveValidator.can_pour(state, 0, 2)
	_assert(c3["valid"] and c3["amount"] == 3, "Should pour all 3 contiguous top layers into empty bottle")

	var exec := MoveExecutor.execute_move(state, 0, 2)
	_assert(exec["success"], "Move execution should succeed")
	_assert(state.bottles[0].to_array() == [0], "Source bottle should have [0]")
	_assert(state.bottles[2].to_array() == [1, 1, 1], "Target bottle should have [1, 1, 1]")

	# Now pouring 0 (top 0) into 2 (top 1) -> invalid color mismatch
	var c4 := MoveValidator.can_pour(state, 0, 2)
	_assert(not c4["valid"] and c4["reason"] == "color_mismatch", "Color mismatch should be rejected")


func _test_contiguous_group_transfer() -> void:
	# Source has 3 of color 2 on top, target has 2 free spaces with color 2 on top -> transfers 2
	var state := PuzzleState.from_config([[1, 2, 2, 2], [2, 2]], 4)
	var exec := MoveExecutor.execute_move(state, 0, 1)
	_assert(exec["success"] and exec["amount"] == 2, "Should transfer limited by target free space (2)")
	_assert(state.bottles[0].to_array() == [1, 2], "Source should have [1, 2]")
	_assert(state.bottles[1].to_array() == [2, 2, 2, 2], "Target should be completed")


func _test_undo_and_restart() -> void:
	var initial := PuzzleState.from_config([[0, 1], [1, 0], []], 2)
	var state := initial.duplicate_state()
	var undo := UndoManager.new()

	var res := MoveExecutor.execute_move(state, 0, 2)
	_assert(res["success"], "Move should succeed")
	undo.record_move(res["from_idx"], res["to_idx"], res["color_id"], res["amount"])
	_assert(state.move_count == 1, "Move count should be 1")

	var ures := undo.undo(state)
	_assert(ures["success"], "Undo should succeed")
	_assert(state.move_count == 0, "Move count should revert to 0")
	_assert(state.bottles[0].to_array() == [0, 1], "Bottle 0 should revert")
	_assert(state.bottles[2].is_empty(), "Bottle 2 should be empty again")


func _test_win_detection() -> void:
	var state := PuzzleState.from_config([[0, 0, 0, 0], [1, 1, 1, 1], []], 4)
	_assert(state.is_won(), "Completed bottles + empty bottle should be won")
	var not_won := PuzzleState.from_config([[0, 0, 0], [0], []], 4)
	_assert(not not_won.is_won(), "Partial uniform bottles should not be won")


func _test_solver_and_hint() -> void:
	var state := PuzzleState.from_config([[0, 1, 0, 1], [1, 0, 1, 0], []], 4)
	# Note: 2 colors with 1 empty bottle of cap 4: actually let's give 2 empty bottles
	var solvable_state := PuzzleState.from_config([[0, 1, 0, 1], [1, 0, 1, 0], [], []], 4)
	var solve_res := PuzzleSolver.solve(solvable_state, 10000)
	_assert(solve_res["solvable"], "2-color puzzle with 2 empty bottles must be solvable")
	_assert(solve_res["moves"].size() >= 4, "Solution should require multiple moves")

	var hint := HintEngine.get_hint(solvable_state)
	_assert(hint["found"], "HintEngine should find a hint")
