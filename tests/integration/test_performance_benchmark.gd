class_name TestPerformanceBenchmark
extends RefCounted
## Measures actual Godot runtime performance for level loading, hints, bottle pooling, and save I/O.

const BOTTLE_SCENE := preload("res://scenes/gameplay/bottle_view.tscn")


func run_all() -> Array[String]:
	var failures: Array[String] = []

	# 1. LevelManager 1,000-level JSON parse & index time
	LevelManager._loaded = false
	var t0 := Time.get_ticks_usec()
	var ok := LevelManager.load_levels()
	var load_ms := (Time.get_ticks_usec() - t0) / 1000.0
	if not ok:
		failures.append("LevelManager failed to load levels")
	print("[Bench] LevelManager.load_levels(1000): %.2f ms" % load_ms)

	# 2. HintEngine latency across Beginner, Normal, Hard, Master
	var sample_ids := [1, 150, 350, 700, 980]
	var total_hint_ms := 0.0
	for lid in sample_ids:
		var lvl := LevelManager.get_level(lid)
		var st := PuzzleState.from_config(lvl["config"], int(lvl.get("capacity", 4)))
		var th0 := Time.get_ticks_usec()
		var hint := HintEngine.get_hint(st)
		var h_ms := (Time.get_ticks_usec() - th0) / 1000.0
		total_hint_ms += h_ms
		if not hint["found"]:
			failures.append("HintEngine failed on level %d" % lid)
		print("[Bench] HintEngine level %d (%s): %.2f ms (exact=%s)" % [lid, lvl["difficulty"], h_ms, str(hint["exact"])])
	print("[Bench] HintEngine avg: %.2f ms" % (total_hint_ms / float(sample_ids.size())))

	# 3. BottleView pool instantiation (14 bottles)
	var tb0 := Time.get_ticks_usec()
	var pool: Array[BottleView] = []
	for i in range(14):
		var bv: BottleView = BOTTLE_SCENE.instantiate()
		pool.append(bv)
	var pool_ms := (Time.get_ticks_usec() - tb0) / 1000.0
	for bv in pool:
		bv.free()
	print("[Bench] BottleView pool(14) instantiate: %.2f ms" % pool_ms)

	# 4. SaveManager atomic write + SHA-256 verify read
	var ts0 := Time.get_ticks_usec()
	SaveManager.save_game()
	SaveManager.load_save()
	var save_ms := (Time.get_ticks_usec() - ts0) / 1000.0
	print("[Bench] SaveManager atomic save+load: %.2f ms" % save_ms)

	return failures
