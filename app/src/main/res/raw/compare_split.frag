#version 300 es
precision highp float;

in vec2 vUv;
out vec4 fragColor;

uniform sampler2D uPinnedTexture;
uniform sampler2D uLiveTexture;
uniform float uDividerX;

void main() {
    if (vUv.x < uDividerX) {
        fragColor = texture(uPinnedTexture, vUv);
    } else {
        fragColor = texture(uLiveTexture, vUv);
    }
}
