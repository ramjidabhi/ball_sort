shader_type canvas_item;

uniform float wave_amplitude : hint_range(0.0, 0.08) = 0.02;
uniform float wave_frequency : hint_range(1.0, 16.0) = 6.0;
uniform float wave_speed : hint_range(0.0, 10.0) = 3.2;
uniform vec4 liquid_color : source_color = vec4(0.2, 0.6, 1.0, 1.0);
uniform vec4 highlight_color : source_color = vec4(0.5, 0.85, 1.0, 1.0);
uniform float is_top_layer = 0.0;

void fragment() {
	float wave = sin(UV.x * wave_frequency + TIME * wave_speed) * wave_amplitude * is_top_layer;
	float edge = UV.y + wave;
	if (edge < 0.0) {
		discard;
	}
	float sheen = smoothstep(0.0, 0.16, 0.16 - abs(UV.x - 0.22)) * 0.22;
	float meniscus = (1.0 - smoothstep(0.0, 0.12, edge)) * is_top_layer * 0.35;
	vec4 col = mix(liquid_color, highlight_color, clamp(sheen + meniscus, 0.0, 1.0));
	COLOR = vec4(col.rgb, liquid_color.a);
}
