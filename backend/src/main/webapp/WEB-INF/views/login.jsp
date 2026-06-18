<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ include file="common/backend_common.jsp" %>

<style>
  /* ============================================================
     苏式构成主义 × 中国高铁精神 — 登录页
     配色：中国红 #C41E3A / 米白 #F5F0E8 / 青蓝 #2B5F8A / 炭黑 #1A1A1A
     点缀：暖橙 #E8833A / 浅黄 #F0D78C
     原则：零渐变、硬轮廓线、几何解构、丝网印刷质感
     ============================================================ */

  :root {
    --cr: #C41E3A;   /* china-red    中国红 */
    --cw: #F5F0E8;   /* cream-white  米白 */
    --cb: #2B5F8A;   /* cyan-blue    青蓝 */
    --ck: #1A1A1A;   /* charcoal     炭黑 */
    --co: #E8833A;   /* warm-orange  暖橙 */
    --cy: #F0D78C;   /* light-yellow 浅黄 */
    --cn: #8B1A2B;   /* dark-red     暗红 */
  }

  * { box-sizing: border-box; margin: 0; padding: 0; }

  body {
    min-height: 100vh;
    display: flex;
    align-items: center;
    justify-content: center;
    background: var(--cw);
    font-family: "PingFang SC", "Microsoft YaHei", "Helvetica Neue", sans-serif;
    overflow: hidden;
    position: relative;
  }

  /* ---- 背景纹理层（复古纸张 + 丝网印刷质感） ---- */
  body::before {
    content: '';
    position: fixed; inset: 0; z-index: 0; pointer-events: none;
    background:
      /* 纸张纹理：随机噪点模拟泛黄纸张 */
      url("data:image/svg+xml,%3Csvg width='400' height='400' xmlns='http://www.w3.org/2000/svg'%3E%3Cfilter id='n'%3E%3CfeTurbulence type='fractalNoise' baseFrequency='0.85' numOctaves='4' stitchTiles='stitch'/%3E%3C/filter%3E%3Crect width='100%25' height='100%25' filter='url(%23n)' opacity='0.04'/%3E%3C/svg%3E");
    opacity: 0.6;
  }

  /* ---- 几何装饰层 ---- */

  /* 左上角放射线簇 — 象征高铁线路网辐射全国 */
  .geo-lines {
    position: fixed; top: 0; left: 0; width: 55vw; height: 50vh;
    z-index: 0; pointer-events: none; opacity: 0.09;
  }
  .geo-lines svg { width: 100%; height: 100%; }

  /* 右上大圆 — 太阳/目标/东方红 */
  .geo-sun {
    position: fixed; top: -12vh; right: -8vw;
    width: 42vw; height: 42vw; max-width: 500px; max-height: 500px;
    border: 5px solid var(--cr); border-radius: 50%;
    z-index: 0; pointer-events: none;
    opacity: 0.18;
  }
  /* 太阳的同心环 */
  .geo-sun::after {
    content: '';
    position: absolute; top: -7%; left: -7%; width: 114%; height: 114%;
    border: 2px solid var(--cr); border-radius: 50%;
    opacity: 0.5;
  }

  /* 左中梯形色块 — 构成主义标志性斜切 */
  .geo-trapezoid {
    position: fixed; left: 0; top: 38vh;
    width: 18vw; height: 30vh; min-width: 140px;
    background: var(--cb);
    clip-path: polygon(0 0, 100% 12%, 100% 100%, 0 88%);
    z-index: 0; pointer-events: none;
    opacity: 0.22;
  }

  /* 右下三角形 — 高铁车头抽象 */
  .geo-triangle {
    position: fixed; right: 3vw; bottom: 5vh;
    width: 0; height: 0;
    border-left: 80px solid transparent;
    border-right: 120px solid transparent;
    border-bottom: 180px solid var(--co);
    opacity: 0.16;
    z-index: 0; pointer-events: none;
    transform: rotate(-8deg);
  }

  /* 底部横条 — 铁轨枕木抽象 */
  .geo-rail {
    position: fixed; bottom: 0; left: 0; right: 0; height: 6px;
    background: var(--ck);
    z-index: 0; pointer-events: none;
    opacity: 0.25;
  }
  .geo-rail::before {
    content: '';
    position: absolute; bottom: 10px; left: 0; right: 0; height: 2px;
    background: var(--ck);
    opacity: 0.5;
  }

  /* 左上矩形框 — 对标苏联海报的标语框 */
  .geo-badge {
    position: fixed; left: 10vw; top: 14vh;
    border: 3px solid var(--ck);
    padding: 10px 20px;
    z-index: 0; pointer-events: none;
    opacity: 0.12;
  }
  .geo-badge::before {
    content: '一 路 向 前';  /* 一心一意向前进的高铁精神 */
    font-size: 13px; font-weight: 900; letter-spacing: 0.4em;
    color: var(--ck); white-space: nowrap;
  }

  /* ---- 登录容器（前景层） ---- */
  .login-scene {
    position: relative; z-index: 1;
    display: flex; flex-direction: column; align-items: center;
  }

  /* LOGO 区 — 几何化高铁符号 */
  .emblem {
    display: flex; align-items: center; gap: 12px; margin-bottom: 28px;
  }
  .emblem-icon {
    width: 56px; height: 56px;
    position: relative;
  }
  /* 外方框 — 构成主义边框 */
  .emblem-icon::before {
    content: '';
    position: absolute; inset: 0;
    border: 3px solid var(--ck);
    transform: rotate(0deg);
  }
  /* 内菱形 — 高铁窗抽象 */
  .emblem-icon::after {
    content: '';
    position: absolute; top: 10px; left: 10px; right: 10px; bottom: 10px;
    background: var(--cr);
    clip-path: polygon(50% 0%, 100% 50%, 50% 100%, 0% 50%);
  }
  /* 菱形中心的横线 — 高铁前进方向 */
  .emblem-icon i {
    position: absolute; top: 50%; left: 18%; right: 18%; height: 3px;
    background: var(--cw); z-index: 1;
    transform: translateY(-50%);
    display: block; font-style: normal;
  }

  .emblem-text h1 {
    font-size: 26px; font-weight: 900; letter-spacing: 0.08em;
    color: var(--ck); line-height: 1.1;
  }
  .emblem-text p {
    font-size: 12px; color: var(--cr); font-weight: 700;
    letter-spacing: 0.25em; margin-top: 2px;
  }

  /* 登录卡片 — 硬边白色面板 */
  .login-card {
    width: 380px;
    background: #FFFFFF;
    border: 3px solid var(--ck);
    padding: 36px 32px 28px;
    position: relative;
    /* 丝网印刷套色偏移 — 右下角红色衬底 */
    box-shadow:
      6px 6px 0 0 var(--cr),
      0 0 0 1px var(--ck) inset;
  }
  /* 卡片左上角切角 — 构成主义对角线语言 */
  .login-card::before {
    content: '';
    position: absolute; top: 0; left: 0;
    width: 0; height: 0;
    border-style: solid;
    border-width: 24px 24px 0 0;
    border-color: var(--cr) transparent transparent transparent;
  }

  /* 表单元素 */
  .form-group { margin-bottom: 22px; }

  .form-label {
    display: block;
    font-size: 11px; font-weight: 700;
    color: var(--ck); letter-spacing: 0.15em;
    margin-bottom: 8px;
    text-transform: uppercase;
  }
  /* 标签前的小方块 — 苏联标牌风格 */
  .form-label::before {
    content: '■';
    color: var(--cr);
    font-size: 8px;
    margin-right: 6px;
    vertical-align: middle;
  }

  .input-group {
    display: flex; align-items: stretch;
    border: 2px solid var(--ck);
    background: var(--cw);
  }
  .input-group:focus-within {
    border-color: var(--cr);
    box-shadow: 3px 3px 0 0 rgba(196,30,58,0.25);
  }

  .input-icon {
    display: flex; align-items: center; justify-content: center;
    width: 42px; flex-shrink: 0;
    background: var(--ck);
    color: var(--cw);
  }

  .input-group input {
    flex: 1; border: none; background: transparent;
    padding: 11px 14px; font-size: 14px; color: var(--ck);
    outline: none; font-family: inherit; min-width: 0;
  }
  .input-group input::placeholder { color: #B0A89C; }

  /* 提交按钮 — 高铁红大按钮 */
  .btn-launch {
    width: 100%; padding: 13px;
    font-size: 14px; font-weight: 700;
    letter-spacing: 0.25em;
    background: var(--cr);
    color: #FFFFFF;
    border: 3px solid var(--ck);
    cursor: pointer;
    position: relative;
    margin-top: 6px;
    display: flex; align-items: center; justify-content: center; gap: 8px;
    transition: background 0.1s;
  }
  .btn-launch:hover { background: var(--cn); }
  .btn-launch:active {
    transform: translate(2px, 2px);
    box-shadow: none;
  }
  /* 按钮的斜角装饰 — 前进箭头 */
  .btn-launch::after {
    content: '→';
    font-size: 18px; font-weight: 900;
  }

  /* 底部提示 */
  .login-hint {
    text-align: center; margin-top: 18px;
    font-size: 11px; color: var(--ck); opacity: 0.5;
    letter-spacing: 0.08em;
  }
  .login-hint code {
    font-family: "SF Mono", "Fira Code", monospace;
    background: var(--cw);
    padding: 2px 8px; border: 1px solid var(--ck);
    color: var(--cr); font-size: 12px; font-weight: 700;
    letter-spacing: 0;
  }

  /* ---- 动效动画 ---- */

  /* 太阳环缓慢旋转 */
  @keyframes orbitSlow {
    from { transform: rotate(0deg); }
    to   { transform: rotate(360deg); }
  }
  .geo-sun::after {
    animation: orbitSlow 60s linear infinite;
  }

  /* 梯形色块呼吸 */
  @keyframes breatheBlock {
    0%, 100% { opacity: 0.22; }
    50%      { opacity: 0.32; }
  }
  .geo-trapezoid {
    animation: breatheBlock 8s ease-in-out infinite;
  }

  /* 标语文字逐字显现 */
  @keyframes revealText {
    from { opacity: 0; letter-spacing: 2em; }
    to   { opacity: 0.18; letter-spacing: 0.3em; }
  }
  .slogan {
    animation: revealText 2s ease-out 0.6s both;
  }

  /* LOGO 菱形脉冲 — 高铁心跳 */
  @keyframes pulseDiamond {
    0%, 100% { transform: scaleY(1); }
    50%      { transform: scaleY(0.82); }
  }
  .emblem-icon::after {
    animation: pulseDiamond 3s ease-in-out infinite;
    transform-origin: center;
  }

  /* 登录卡片入场 */
  @keyframes cardSlideIn {
    from { opacity: 0; transform: translateY(30px); }
    to   { opacity: 1; transform: translateY(0); }
  }
  .login-card {
    animation: cardSlideIn 0.7s ease-out 0.2s both;
  }

  /* 表单字段逐个入场 */
  @keyframes fieldFadeIn {
    from { opacity: 0; transform: translateX(-10px); }
    to   { opacity: 1; transform: translateX(0); }
  }
  .form-group:nth-child(1) { animation: fieldFadeIn 0.5s ease-out 0.4s both; }
  .form-group:nth-child(2) { animation: fieldFadeIn 0.5s ease-out 0.55s both; }
  button[type="submit"]    { animation: fieldFadeIn 0.5s ease-out 0.7s both; }

  /* 按钮悬停 — 斜线下划线展开 */
  .btn-launch {
    transition: background 0.12s, letter-spacing 0.3s;
  }
  .btn-launch:hover {
    letter-spacing: 0.4em;
  }

  /* 提交闪光动画 */
  .flash-once {
    animation: hammerFlash 0.5s ease-out;
  }
  @keyframes hammerFlash {
    0%   { box-shadow: 6px 6px 0 0 var(--cr), 0 0 0 0 rgba(196,30,58,0.6); }
    50%  { box-shadow: 6px 6px 0 0 var(--cr), 0 0 0 10px rgba(196,30,58,0); }
    100% { box-shadow: 6px 6px 0 0 var(--cr), 0 0 0 0 rgba(196,30,58,0); }
  }

  /* 右下角装饰文字 — 苏式标语 */
  .slogan {
    position: fixed; right: 6vw; bottom: 7vh;
    font-size: 10px; font-weight: 900; color: var(--ck);
    letter-spacing: 0.3em; opacity: 0.18;
    z-index: 0; pointer-events: none;
    writing-mode: vertical-rl;
  }
</style>

<!--
  几何装饰元素（纯 CSS + SVG，零图片依赖）
  布局策略：背景层用 fixed 定位铺满视口，前景 login-card 用 z-index 浮在最上面
-->

<!-- 放射线 SVG — 左上原点向外辐射，象征全国高铁网 -->
<div class="geo-lines">
  <svg viewBox="0 0 600 500">
    <g stroke="#1A1A1A" stroke-width="1.5">
      <line x1="0" y1="0" x2="600" y2="200"/>
      <line x1="0" y1="0" x2="600" y2="350"/>
      <line x1="0" y1="0" x2="450" y2="500"/>
      <line x1="0" y1="0" x2="280" y2="500"/>
      <line x1="0" y1="0" x2="100" y2="500"/>
      <line x1="0" y1="0" x2="600" y2="80"/>
    </g>
    <!-- 沿线的圆点 — 车站抽象 -->
    <g fill="#C41E3A">
      <circle cx="350" cy="118" r="4"/>
      <circle cx="480" cy="278" r="5"/>
      <circle cx="260" cy="460" r="3.5"/>
      <circle cx="520" cy="68" r="3"/>
    </g>
  </svg>
</div>

<div class="geo-sun"></div>
<div class="geo-trapezoid"></div>
<div class="geo-triangle"></div>
<div class="geo-rail"></div>
<div class="geo-badge"></div>
<div class="slogan">追风逐电 中国速度</div>

<!-- ========== 登录表单（前景） ========== -->
<div class="login-scene">
  <div class="emblem">
    <div class="emblem-icon"><i></i></div>
    <div class="emblem-text">
      <h1>NEXT 12306</h1>
      <p>中国高铁票务系统</p>
    </div>
  </div>

  <form class="login-card" method="post" action="/login.page" autocomplete="off"
        onsubmit="return onLogin(event)">

    <div class="form-group">
      <span class="form-label">身份识别</span>
      <div class="input-group">
        <span class="input-icon">
          <svg width="16" height="16" viewBox="0 0 16 16" fill="none">
            <circle cx="6" cy="4.5" r="2.5" stroke="currentColor" stroke-width="1.5"/>
            <path d="M1.5 14c0-2.5 2-4.5 4.5-4.5s4.5 2 4.5 4.5" stroke="currentColor" stroke-width="1.5" stroke-linecap="round"/>
          </svg>
        </span>
        <input type="text" id="username" name="username" placeholder="输入用户名" required autofocus>
      </div>
    </div>

    <div class="form-group">
      <span class="form-label">通行密钥</span>
      <div class="input-group">
        <span class="input-icon">
          <svg width="16" height="16" viewBox="0 0 16 16" fill="none">
            <rect x="2.5" y="7" width="11" height="7" rx="1.5" stroke="currentColor" stroke-width="1.5"/>
            <circle cx="8" cy="9.5" r="1" stroke="currentColor" stroke-width="1.5"/>
            <path d="M8 11v1" stroke="currentColor" stroke-width="1.5" stroke-linecap="round"/>
            <path d="M5 7V5a3 3 0 016 0v2" stroke="currentColor" stroke-width="1.5"/>
          </svg>
        </span>
        <input type="password" id="password" name="password" placeholder="输入密码" required>
      </div>
    </div>

    <button type="submit" class="btn-launch">发 车</button>

    <div class="login-hint">
      测试环境可用 <code>/mockLogin.page</code> 免密进站 &middot; 按 <span style="font-weight:900;letter-spacing:0.1em">ENTER</span> 启程
    </div>
  </form>
</div>

<script>
  function onLogin(e) {
    e.preventDefault();
    var card = document.querySelector('.login-card');
    card.classList.add('flash-once');
    setTimeout(function(){ card.classList.remove('flash-once'); }, 500);
    setTimeout(function(){ e.target.submit(); }, 350);
  }
</script>
