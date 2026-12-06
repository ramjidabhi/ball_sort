class_name TestSystemsIntegration
extends RefCounted
## Integration tests for SaveManager, EconomyManager, LevelManager, AdManager, and Scene loading.

var failures: Array[String] = []


func run_all() -> Array[String]:
	failures.clear()
	_test_level_manager_loaded_1000()
	_test_save_and_corruption_recovery()
	_test_economy_progression()
	_test_all_scenes_loadable()
	return failures


func _assert(cond: bool, msg: String) -> void:
	if not cond:
		failures.append(msg)


func _test_level_manager_loaded_1000() -> void:
	_assert(LevelManager.load_levels(), "LevelManager must load levels.json")
	_assert(LevelManager.get_level_count() == 1000, "LevelManager must contain 1000 levels (got %d)" % LevelManager.get_level_count())
	var l1 := LevelManager.get_level(1)
	var l1000 := LevelManager.get_level(1000)
	_assert(int(l1.get("id", 0)) == 1 and l1.get("difficulty") == "beginner", "Level 1 metadata check")
	_assert(int(l1000.get("id", 0)) == 1000 and l1000.get("difficulty") == "master", "Level 1000 metadata check")


func _test_save_and_corruption_recovery() -> void:
	SaveManager.data = SaveManager.create_default_save()
	SaveManager.data["coins"] = 777
	_assert(SaveManager.save_game(), "Primary save should succeed")
	# Save again so backup holds coins=777
	SaveManager.data["coins"] = 888
	_assert(SaveManager.save_game(), "Second save should rotate backup")

	# Corrupt primary save file
	var f := FileAccess.open(SaveManager.SAVE_PATH, FileAccess.WRITE)
	f.store_string("{corrupted_json")
	f.close()

	SaveManager.load_save()
	_assert(int(SaveManager.data.get("coins", 0)) == 777, "Corrupted primary save should recover from backup (got %d)" % int(SaveManager.data.get("coins", 0)))

	# Reset to clean default after test
	SaveManager.data = SaveManager.create_default_save()
	SaveManager.save_game()


func _test_economy_progression() -> void:
	SaveManager.data = SaveManager.create_default_save()
	var start_coins := EconomyManager.get_coins()
	EconomyManager.add_coins(100, "test")
	_assert(EconomyManager.get_coins() == start_coins + 100, "Coins should increase by 100")
	_assert(EconomyManager.spend_coins(50), "Should spend 50 coins")
	_assert(not EconomyManager.spend_coins(999999), "Should reject overspending")

	SaveManager.record_level_completion(1, 5, 3)
	_assert(SaveManager.is_level_completed(1), "Level 1 should be marked completed")
	_assert(SaveManager.get_level_stars(1) == 3, "Level 1 stars should be 3")
	_assert(int(SaveManager.data.get("highest_unlocked_level", 1)) == 2, "Level 2 should be unlocked")

	SaveManager.data = SaveManager.create_default_save()
	SaveManager.save_game()


func _test_all_scenes_loadable() -> void:
	var scene_paths := [
		"res://scenes/boot/boot_screen.tscn",
		"res://scenes/menu/home_screen.tscn",
		"res://scenes/level_select/level_select_screen.tscn",
		"res://scenes/gameplay/gameplay_screen.tscn",
		"res://scenes/gameplay/bottle_view.tscn",
		"res://scenes/settings/settings_screen.tscn",
		"res://scenes/shop/shop_screen.tscn",
		"res://scenes/popups/popup_overlay.tscn",
	]
	for p in scene_paths:
		var res := ResourceLoader.load(p)
		_assert(res != null, "Scene must load cleanly: %s" % p)
