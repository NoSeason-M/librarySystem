<script setup lang="ts">
// 交互动画角色场景组件 —— 登录/注册页左侧复用。
// 纯渲染组件：动画引擎由父页面通过 src/lib/animatedCharacters.ts 在页面根节点上启动，
// 本组件只负责输出角色 HTML 与 CSS（id 与引擎查找约定一致）。
</script>

<template>
  <div class="characters-scene">
    <!-- Purple character -->
    <div class="character char-purple" id="char-purple">
      <div class="eyes" id="purple-eyes" style="left:45px;top:40px;gap:28px;">
        <div class="eyeball" id="purple-eye-l" style="width:18px;height:18px;">
          <div class="pupil" id="purple-pupil-l" style="width:7px;height:7px;"></div>
        </div>
        <div class="eyeball" id="purple-eye-r" style="width:18px;height:18px;">
          <div class="pupil" id="purple-pupil-r" style="width:7px;height:7px;"></div>
        </div>
      </div>
    </div>
    <!-- Black character -->
    <div class="character char-black" id="char-black">
      <div class="eyes" id="black-eyes" style="left:26px;top:32px;gap:20px;">
        <div class="eyeball" id="black-eye-l" style="width:16px;height:16px;">
          <div class="pupil" id="black-pupil-l" style="width:6px;height:6px;"></div>
        </div>
        <div class="eyeball" id="black-eye-r" style="width:16px;height:16px;">
          <div class="pupil" id="black-pupil-r" style="width:6px;height:6px;"></div>
        </div>
      </div>
    </div>
    <!-- Orange character -->
    <div class="character char-orange" id="char-orange">
      <div class="eyes" id="orange-eyes" style="left:82px;top:90px;gap:28px;">
        <div class="bare-pupil" id="orange-pupil-l"></div>
        <div class="bare-pupil" id="orange-pupil-r"></div>
      </div>
      <div class="orange-mouth" id="orange-mouth" style="left:90px;top:120px;"></div>
    </div>
    <!-- Yellow character -->
    <div class="character char-yellow" id="char-yellow">
      <div class="eyes" id="yellow-eyes" style="left:52px;top:40px;gap:20px;">
        <div class="bare-pupil" id="yellow-pupil-l"></div>
        <div class="bare-pupil" id="yellow-pupil-r"></div>
      </div>
      <div class="yellow-mouth" id="yellow-mouth" style="left:40px;top:88px;"></div>
    </div>
  </div>
</template>

<style scoped>
.characters-scene { position: relative; width: 480px; height: 360px; }

.character {
  position: absolute;
  bottom: 0;
  transition: all 0.7s ease-in-out;
  transform-origin: bottom center;
  /* 入场动画：从下方升起 + 淡入（translate 与引擎的 transform 互不冲突） */
  animation: charRise 0.9s cubic-bezier(0.22, 0.7, 0.25, 1) both;
}

.char-purple {
  left: 60px;
  width: 170px;
  height: 370px;
  background: #6C3FF5;
  border-radius: 10px 10px 0 0;
  z-index: 1;
}
.char-black {
  left: 220px;
  width: 115px;
  height: 290px;
  background: #2D2D2D;
  border-radius: 8px 8px 0 0;
  z-index: 2;
}
.char-orange {
  left: 0;
  width: 230px;
  height: 190px;
  background: #FF9B6B;
  border-radius: 115px 115px 0 0;
  z-index: 3;
}
.char-yellow {
  left: 290px;
  width: 135px;
  height: 215px;
  background: #E8D754;
  border-radius: 68px 68px 0 0;
  z-index: 4;
}

.eyes { position: absolute; display: flex; transition: all 0.7s ease-in-out; }

.eyeball {
  border-radius: 50%;
  background: white;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: height 0.15s ease;
  overflow: hidden;
}
.pupil { border-radius: 50%; background: #2D2D2D; transition: transform 0.1s ease-out; }

.bare-pupil {
  width: 12px;
  height: 12px;
  border-radius: 50%;
  background: #2D2D2D;
  transition: transform 0.7s ease-in-out;
}

.yellow-mouth {
  position: absolute;
  width: 50px;
  height: 4px;
  background: #2D2D2D;
  border-radius: 2px;
  transition: all 0.7s ease-in-out;
}

.orange-mouth {
  position: absolute;
  width: 28px;
  height: 14px;
  border: 3px solid #2D2D2D;
  border-top: none;
  border-radius: 0 0 14px 14px;
  opacity: 0;
  transition: all 0.7s ease-in-out;
}
.orange-mouth.visible { opacity: 1; }

@keyframes shakeHead {
  0%, 100% { translate: 0 0; }
  10%  { translate: -9px 0; }
  20%  { translate: 7px 0; }
  30%  { translate: -6px 0; }
  40%  { translate: 5px 0; }
  50%  { translate: -4px 0; }
  60%  { translate: 3px 0; }
  70%  { translate: -2px 0; }
  80%  { translate: 1px 0; }
  90%  { translate: -0.5px 0; }
}
.eyes.shake-head, .yellow-mouth.shake-head, .orange-mouth.shake-head {
  animation: shakeHead 0.8s cubic-bezier(0.36, 0.07, 0.19, 0.97) both;
}

/* 角色入场：从后到前依次升起 */
.char-purple { animation-delay: 0.05s; }
.char-black  { animation-delay: 0.2s; }
.char-orange { animation-delay: 0.35s; }
.char-yellow { animation-delay: 0.5s; }

@keyframes charRise {
  from { opacity: 0; translate: 0 90px; }
  to   { opacity: 1; translate: 0 0; }
}

@media (prefers-reduced-motion: reduce) {
  .character { animation: none; }
}
</style>
