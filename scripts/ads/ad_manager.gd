extends Node
## Central advertising coordinator. Enforces non-intrusive rules, consent, and offline safety.

var _adapter: AdAdapter
var _is_pouring: bool = false
var _levels_since_interstitial: int = 0


func _ready() -> void:
	_setup_adapter()
	EventBus.pouring_started.connect(func(): _is_pouring = true)
	EventBus.pouring_finished.connect(func(): _is_pouring = false)
	EventBus.privacy_consent_changed.connect(_on_consent_changed)
	EventBus.remove_ads_purchased.connect(func(): set_banner_visible(false))


func _setup_adapter() -> void:
	var admob := AdMobAdapter.new()
	var use_test := OS.is_debug_build()
	var personalized := bool(SaveManager.get_setting("personalized_ads_consent", false))
	admob.initialize(use_test, personalized)
	if admob.is_available():
		_adapter = admob
	else:
		_adapter = NullAdAdapter.new()

	_adapter.rewarded_ad_completed.connect(_on_rewarded_completed)
	_adapter.rewarded_ad_failed.connect(_on_rewarded_failed)


func is_ad_service_available() -> bool:
	return _adapter != null and _adapter.is_available()


## Requests a rewarded ad. Never simulates success when offline or unavailable.
func show_rewarded_ad(placement: String) -> void:
	if _is_pouring:
		EventBus.toast_requested.emit("Finish pouring first.")
		return
	if not is_ad_service_available():
		EventBus.popup_requested.emit("no_internet", {"reason": "ads_unavailable"})
		return
	_adapter.show_rewarded(placement)


## Shows an interstitial between levels only when eligible, not pouring, and ads not removed.
func maybe_show_interstitial_on_level_complete() -> void:
	if EconomyManager.has_removed_ads():
		return
	if _is_pouring:
		return
	_levels_since_interstitial += 1
	var freq := int(GameConfig.ECONOMY["interstitial_frequency_levels"])
	if _levels_since_interstitial < freq:
		return
	if is_ad_service_available() and _adapter.is_interstitial_ready():
		_levels_since_interstitial = 0
		_adapter.show_interstitial()


func set_banner_visible(visible: bool) -> void:
	if EconomyManager.has_removed_ads():
		visible = false
	if _adapter != null:
		_adapter.set_banner_visible(visible)


func _on_rewarded_completed(placement: String) -> void:
	AnalyticsManager.track_event("rewarded_ad_completed", {"placement": placement})
	if placement == "free_coins":
		var amount := int(GameConfig.ECONOMY["rewarded_ad_coins"])
		EconomyManager.add_coins(amount, "rewarded_ad")
		AudioManager.play_sfx("reward")
		EventBus.toast_requested.emit("+%d Coins!" % amount)
	elif placement == "free_hint":
		EconomyManager.add_hints(1)
		AudioManager.play_sfx("reward")
		EventBus.toast_requested.emit("+1 Hint!")


func _on_rewarded_failed(_placement: String, reason: String) -> void:
	EventBus.toast_requested.emit("Ad unavailable (%s)." % reason)


func _on_consent_changed(granted: bool) -> void:
	if _adapter != null:
		_adapter.initialize(OS.is_debug_build(), granted)
