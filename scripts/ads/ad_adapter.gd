class_name AdAdapter
extends RefCounted
## Abstract advertising adapter interface for Color Flow.

signal rewarded_ad_completed(placement: String)
signal rewarded_ad_failed(placement: String, reason: String)
signal interstitial_closed()


func initialize(_use_test_ads: bool, _personalized_consent: bool) -> void:
	pass


func is_available() -> bool:
	return false


func is_rewarded_ready() -> bool:
	return false


func is_interstitial_ready() -> bool:
	return false


func show_rewarded(placement: String) -> void:
	rewarded_ad_failed.emit(placement, "adapter_unavailable")


func show_interstitial() -> void:
	interstitial_closed.emit()


func set_banner_visible(_visible: bool) -> void:
	pass
