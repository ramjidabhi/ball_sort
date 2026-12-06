extends Node
## Global signal bus decoupling gameplay, UI, economy, audio, ads, and analytics.

# Gameplay lifecycle
signal level_started(level_id: int)
signal level_restarted(level_id: int)
signal level_completed(level_id: int, moves: int, stars: int, reward_coins: int)
signal level_abandoned(level_id: int, moves: int)

# Puzzle actions
signal move_executed(from_idx: int, to_idx: int, color_id: int, amount: int)
signal move_undone()
signal invalid_move_attempted(from_idx: int, to_idx: int)
signal hint_requested()
signal hint_provided(from_idx: int, to_idx: int)
signal extra_bottle_added()
signal pouring_started()
signal pouring_finished()

# Economy & progression
signal coins_changed(new_balance: int, delta: int)
signal hints_changed(new_count: int)
signal extra_bottles_changed(new_count: int)
signal cosmetic_unlocked(category: String, item_id: String)
signal theme_changed(theme_id: String)
signal bottle_skin_changed(skin_id: String)
signal remove_ads_purchased()
signal daily_reward_claimed(day_index: int, reward_coins: int)

# Settings & accessibility
signal settings_changed()
signal colorblind_mode_changed(enabled: bool)
signal low_end_graphics_changed(enabled: bool)
signal reduced_animation_changed(enabled: bool)
signal privacy_consent_changed(granted: bool)

# UI & Navigation
signal popup_requested(popup_name: String, payload: Dictionary)
signal screen_changed(screen_name: String)
signal toast_requested(message: String)
