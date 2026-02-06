<template>
  <div ref="container" class="aurora-container"></div>
</template>

<script>
import { Renderer, Program, Mesh, Color, Triangle } from 'ogl';


const VERT = `#version 300 es
in vec2 position;
void main() {
  gl_Position = vec4(position, 0.0, 1.0);
}
`;

const FRAG = `#version 300 es
precision highp float;

uniform float uTime;
uniform float uAmplitude;
uniform vec3 uColorStops[3];
uniform vec2 uResolution;
uniform float uBlend;

out vec4 fragColor;

vec3 permute(vec3 x) {
  return mod(((x * 34.0) + 1.0) * x, 289.0);
}

float snoise(vec2 v){
  const vec4 C = vec4(
      0.211324865405187, 0.366025403784439,
      -0.577350269189626, 0.024390243902439
  );
  vec2 i  = floor(v + dot(v, C.yy));
  vec2 x0 = v - i + dot(i, C.xx);
  vec2 i1 = (x0.x > x0.y) ? vec2(1.0, 0.0) : vec2(0.0, 1.0);
  vec4 x12 = x0.xyxy + C.xxzz;
  x12.xy -= i1;
  i = mod(i, 289.0);

  vec3 p = permute(
      permute(i.y + vec3(0.0, i1.y, 1.0))
    + i.x + vec3(0.0, i1.x, 1.0)
  );

  vec3 m = max(
      0.5 - vec3(
          dot(x0, x0),
          dot(x12.xy, x12.xy),
          dot(x12.zw, x12.zw)
      ), 
      0.0
  );
  m = m * m;
  m = m * m;

  vec3 x = 2.0 * fract(p * C.www) - 1.0;
  vec3 h = abs(x) - 0.5;
  vec3 ox = floor(x + 0.5);
  vec3 a0 = x - ox;
  m *= 1.79284291400159 - 0.85373472095314 * (a0*a0 + h*h);

  vec3 g;
  g.x  = a0.x  * x0.x  + h.x  * x0.y;
  g.yz = a0.yz * x12.xz + h.yz * x12.yw;
  return 130.0 * dot(m, g);
}

struct ColorStop {
  vec3 color;
  float position;
};

#define COLOR_RAMP(colors, factor, finalColor) {              \
  int index = 0;                                            \
  for (int i = 0; i < 2; i++) {                               \
     ColorStop currentColor = colors[i];                    \
     bool isInBetween = currentColor.position <= factor;    \
     index = int(mix(float(index), float(i), float(isInBetween))); \
  }                                                         \
  ColorStop currentColor = colors[index];                   \
  ColorStop nextColor = colors[index + 1];                  \
  float range = nextColor.position - currentColor.position; \
  float lerpFactor = (factor - currentColor.position) / range; \
  finalColor = mix(currentColor.color, nextColor.color, lerpFactor); \
}

void main() {
  vec2 uv = gl_FragCoord.xy / uResolution;
  
  ColorStop colors[3];
  colors[0] = ColorStop(uColorStops[0], 0.0);
  colors[1] = ColorStop(uColorStops[1], 0.5);
  colors[2] = ColorStop(uColorStops[2], 1.0);
  
  vec3 rampColor;
  COLOR_RAMP(colors, uv.x, rampColor);
  
  float height = snoise(vec2(uv.x * 2.0 + uTime * 0.1, uTime * 0.25)) * 0.5 * uAmplitude;
  height = exp(height);
  height = (uv.y * 2.0 - height + 0.2);
  float intensity = 0.6 * height;
  
  float midPoint = 0.20;
  float auroraAlpha = smoothstep(midPoint - uBlend * 0.5, midPoint + uBlend * 0.5, intensity);
  
  vec3 auroraColor = intensity * rampColor;
  
  fragColor = vec4(auroraColor * auroraAlpha, auroraAlpha);
}
`;

export default {
  name: 'Aurora',
  
  props: {
    colorStops: {
      type: Array,
      default: () => ['#5227FF', '#7cff67', '#5227FF']
    },
    amplitude: {
      type: Number,
      default: 1.0
    },
    blend: {
      type: Number,
      default: 0.5
    },
    speed: {
      type: Number,
      default: 1.0
    },
    time: {
      type: Number,
      default: 0
    }
  },
  
  mounted() {
    this.initWebGL();
  },
  
  beforeDestroy() {
    this.cleanup();
  },
  
  methods: {
    initWebGL() {
      const container = this.$refs.container;
      if (!container) return;
   
  // 确保容器全屏
  container.style.cssText = `
    position: fixed !important;
    top: 0 !important;
    left: 0 !important;
    width: 100vw !important;
    height: 100vh !important;
    z-index: -1 !important;
    pointer-events: none !important;
    background: transparent !important;
  `;
  
      
      // 创建渲染器
      this.renderer = new Renderer({
        alpha: true,
        premultipliedAlpha: true,
        antialias: true
      });
      
      const gl = this.renderer.gl;
      gl.clearColor(0, 0, 0, 0);
      gl.enable(gl.BLEND);
      gl.blendFunc(gl.ONE, gl.ONE_MINUS_SRC_ALPHA);
      gl.canvas.style.backgroundColor = 'transparent';
      
      // 设置大小
      this.resize = () => {
        if (!container) return;
        const width = container.offsetWidth;
        const height = container.offsetHeight;
        this.renderer.setSize(width, height);
        if (this.program) {
          this.program.uniforms.uResolution.value = [width, height];
        }
      };
      
      window.addEventListener('resize', this.resize);
      
      // 创建几何体
      const geometry = new Triangle(gl);
      if (geometry.attributes.uv) {
        delete geometry.attributes.uv;
      }
      
      // 转换颜色
      const colorStopsArray = this.colorStops.map(hex => {
        const c = new Color(hex);
        return [c.r, c.g, c.b];
      });
      
      // 创建着色器程序
      this.program = new Program(gl, {
        vertex: VERT,
        fragment: FRAG,
        uniforms: {
          uTime: { value: this.time },
          uAmplitude: { value: this.amplitude },
          uColorStops: { value: colorStopsArray },
          uResolution: { value: [container.offsetWidth, container.offsetHeight] },
          uBlend: { value: this.blend }
        }
      });
      
      // 创建网格
      this.mesh = new Mesh(gl, { geometry, program: this.program });
      
      // 添加到 DOM
      container.appendChild(gl.canvas);
      
      // 初始调整大小
      this.resize();
      
      // 开始动画
      this.startAnimation();
    },
    
    startAnimation() {
      const animate = (t) => {
        if (!this.animationRunning) return;
        
        this.animationId = requestAnimationFrame(animate);
        
        // 更新 uniform 值
        this.program.uniforms.uTime.value = (t * 0.01 * this.speed) * 0.1;
        this.program.uniforms.uAmplitude.value = this.amplitude;
        this.program.uniforms.uBlend.value = this.blend;
        
        // 更新颜色
        const colorStopsArray = this.colorStops.map(hex => {
          const c = new Color(hex);
          return [c.r, c.g, c.b];
        });
        this.program.uniforms.uColorStops.value = colorStopsArray;
        
        // 渲染
        this.renderer.render({ scene: this.mesh });
      };
      
      this.animationRunning = true;
      this.animationId = requestAnimationFrame(animate);
    },
    
    stopAnimation() {
      this.animationRunning = false;
      if (this.animationId) {
        cancelAnimationFrame(this.animationId);
      }
    },
    
    cleanup() {
      this.stopAnimation();
      window.removeEventListener('resize', this.resize);
      
      if (this.renderer && this.renderer.gl.canvas) {
        const canvas = this.renderer.gl.canvas;
        if (canvas.parentNode) {
          canvas.parentNode.removeChild(canvas);
        }
      }
    }
  },
  
  watch: {
    colorStops(newVal) {
      if (this.program) {
        const colorStopsArray = newVal.map(hex => {
          const c = new Color(hex);
          return [c.r, c.g, c.b];
        });
        this.program.uniforms.uColorStops.value = colorStopsArray;
      }
    },
    amplitude(newVal) {
      if (this.program) {
        this.program.uniforms.uAmplitude.value = newVal;
      }
    },
    blend(newVal) {
      if (this.program) {
        this.program.uniforms.uBlend.value = newVal;
      }
    },
    speed(newVal) {
      // 速度会在动画循环中动态更新
    }
  }
};
</script>

<style scoped>
/* 使用 scoped 防止样式冲突 */
.aurora-container {
  position: fixed !important;
  top: 0 !important;
  left: 0 !important;
  width: 100vw !important;
  height: 100vh !important;
  z-index: -10 !important;
  pointer-events: none !important;
  background: transparent !important;
}
</style>
