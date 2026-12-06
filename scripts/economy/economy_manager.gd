extends Node
## Manages player coins, hints, extra bottles, daily login rewards, cosmetics, and remove-ads state.


func get_coins() -> int:
	return int(SaveManager.data.get("coins", 0))


func add_coins(amount: int, reason: String = "") -> void:
	if amount <= 0:
		return
	var updated := get_coins() + amount
	SaveManager.data["coins"] = updated
	SaveManager.save_game()
	EventBus.coins_changed.emit(updated, amount)
	if not reason.is_empty():
		AnalyticsManager.track_event("coins_earned", {"amount": amount, "reason": reason})


func spend_coins(amount: int) -> bool:
	if amount <= 0:
		return true
	var current := get_coins()
	if current < amount:
		return false
	var updated := current - amount
	SaveManager.data["coins"] = updated
	SaveManager.save_game()
	EventBus.coins_changed.emit(updated, -amount)
	return true


func get_hints() -> int:
	return int(SaveManager.data.get("hints", 0))


func add_hints(amount: int) -> void:
	if amount <= 0:
		return
	var updated := get_hints() + amount
	SaveManager.data["hints"] = updated
	SaveManager.save_game()
	EventBus.hints_changed.emit(updated)


func consume_hint() -> bool:
	var current := get_hints()
	if current > 0:
		SaveManager.data["hints"] = current - 1
		SaveManager.save_game()
		EventBus.hints_changed.emit(current - 1)
		return true
	# Allow purchasing a hint directly with coins if out of stock
	var cost := int(GameConfig.ECONOMY["hint_cost"])
	if spend_coins(cost):
		return true
	return false


func get_extra_bottles() -> int:
	return int(SaveManager.data.get("extra_bottles", 0))


func add_extra_bottles(amount: int) -> void:
	if amount <= 0:
		return
	var updated := get_extra_bottles() + amount
	SaveManager.data["extra_bottles"] = updated
	SaveManager.save_game()
	EventBus.extra_bottles_changed.emit(updated)


func consume_extra_bottle() -> bool:
	var current := get_extra_bottles()
	if current > 0:
		SaveManager.data["extra_bottles"] = current - 1
		SaveManager.save_game()
		EventBus.extra_bottles_changed.emit(current - 1)
		return true
	var cost := int(GameConfig.ECONOMY["extra_bottle_cost"])
	if spend_coins(cost):
		return true
	return false


## Calculates coin reward for completing a level, including streak bonus.
func calculate_level_reward(level_id: int, stars: int) -> int:
	var base := int(GameConfig.ECONOMY["base_level_reward"]) + (stars - 1) * 5
	var streak := int(SaveManager.data.get("win_streak", 0))
	var streak_bonus := mini(
		int(GameConfig.ECONOMY["max_streak_bonus"]),
		streak * int(GameConfig.ECONOMY["streak_bonus_per_level"])
	)
	var tier_bonus := int(floor(float(level_id) / 200.0)) * 5
	return base + streak_bonus + tier_bonus


## Returns true if the player can claim today's daily reward.
func can_claim_daily_reward() -> bool:
	var today := Time.get_date_string_from_system()
	return str(SaveManager.data.get("last_daily_claim_date", "")) != today


func get_daily_reward_day() -> int:
	return int(SaveManager.data.get("daily_reward_day", 0)) % 7


func claim_daily_reward() -> int:
	if not can_claim_daily_reward():
		return 0
	var day_idx := get_daily_reward_day()
	var rewards: Array = GameConfig.ECONOMY["daily_rewards"]
	var amount := int(rewards[day_idx])
	SaveManager.data["last_daily_claim_date"] = Time.get_date_string_from_system()
	SaveManager.data["daily_reward_day"] = (day_idx + 1) % 7
	add_coins(amount, "daily_reward")
	EventBus.daily_reward_claimed.emit(day_idx, amount)
	return amount


func is_theme_unlocked(theme_id: String) -> bool:
	return theme_id in SaveManager.data.get("unlocked_themes", ["midnight_aurora"])


func unlock_or_select_theme(theme_id: String) -> bool:
	if not GameConfig.THEMES.has(theme_id):
		return false
	if is_theme_unlocked(theme_id):
		SaveManager.data["selected_theme"] = theme_id
		SaveManager.save_game()
		EventBus.theme_changed.emit(theme_id)
		return true
	var cost := int(GameConfig.THEMES[theme_id]["cost"])
	if not spend_coins(cost):
		return false
	var unlocked: Array = SaveManager.data.get("unlocked_themes", ["midnight_aurora"])
	unlocked.append(theme_id)
	SaveManager.data["unlocked_themes"] = unlocked
	SaveManager.data["selected_theme"] = theme_id
	SaveManager.save_game()
	EventBus.cosmetic_unlocked.emit("theme", theme_id)
	EventBus.theme_changed.emit(theme_id)
	return true


func is_skin_unlocked(skin_id: String) -> bool:
	return skin_id in SaveManager.data.get("unlocked_skins", ["classic_vial"])


func unlock_or_select_skin(skin_id: String) -> bool:
	if not GameConfig.BOTTLE_SKINS.has(skin_id):
		return false
	if is_skin_unlocked(skin_id):
		SaveManager.data["selected_skin"] = skin_id
		SaveManager.save_game()
		EventBus.bottle_skin_changed.emit(skin_id)
		return true
	var cost := int(GameConfig.BOTTLE_SKINS[skin_id]["cost"])
	if not spend_coins(cost):
		return false
	var unlocked: Array = SaveManager.data.get("unlocked_skins", ["classic_vial"])
	unlocked.append(skin_id)
	SaveManager.data["unlocked_skins"] = unlocked
	SaveManager.data["selected_skin"] = skin_id
	SaveManager.save_game()
	EventBus.cosmetic_unlocked.emit("skin", skin_id)
	EventBus.bottle_skin_changed.emit(skin_id)
	return true


func has_removed_ads() -> bool:
	return bool(SaveManager.data.get("remove_ads", false))


## Called ONLY by verified billing callback or store restore; never simulated.
func grant_remove_ads() -> void:
	SaveManager.data["remove_ads"] = true
	SaveManager.save_game()
	EventBus.remove_ads_purchased.emit()
