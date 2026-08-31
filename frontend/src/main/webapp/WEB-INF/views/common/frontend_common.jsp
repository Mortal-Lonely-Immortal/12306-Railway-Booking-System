<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<meta charset="UTF-8">
<meta name="viewport" content="width=device-width, initial-scale=1.0">
<title>NEXT 12306 — 中国高铁票务系统</title>
<link rel="preconnect" href="https://fonts.googleapis.com">
<link rel="preconnect" href="https://fonts.gstatic.com" crossorigin>
<link href="https://fonts.googleapis.com/css2?family=Inter:wght@400;500;600;700;900&display=swap" rel="stylesheet">
<script src="https://unpkg.com/vue@3.4.27/dist/vue.global.prod.js"></script>

<style>
  /*
    苏式构成主义 × 中国高铁精神 — 前台用户端样式
    配色：中国红 #C41E3A / 米白 #F5F0E8 / 青蓝 #2B5F8A / 炭黑 #1A1A1A
    原则：零渐变、硬轮廓线、几何解构、丝网印刷质感
  */

  :root {
    --cr: #C41E3A;      /* china-red   中国红 */
    --cr-dim: rgba(196,30,58,0.14);
    --cw: #F5F0E8;      /* cream-white 米白 */
    --cb: #2B5F8A;      /* cyan-blue   青蓝 */
    --ck: #1A1A1A;      /* charcoal    炭黑 */
    --co: #E8833A;      /* warm-orange 暖橙 */
    --cy: #F0D78C;      /* light-yellow浅黄 */
    --white: #FFFFFF;
    --text: #1A1A1A;
    --text-dim: #6B6560;
    --border: rgba(26,26,26,0.15);
    --border-solid: rgba(26,26,26,0.3);
    --font: 'Inter', 'PingFang SC', 'Microsoft YaHei', system-ui, -apple-system, sans-serif;
    --font-mono: 'SF Mono', 'Cascadia Code', 'JetBrains Mono', monospace;
    --shadow-hard: 4px 4px 0 0 var(--cr);
  }

  *, *::before, *::after { margin: 0; padding: 0; box-sizing: border-box; }

  body {
    font-family: var(--font);
    font-size: 14px; line-height: 1.5;
    color: var(--text); background: var(--cw);
    -webkit-font-smoothing: antialiased;
  }

  a { color: var(--ck); text-decoration: underline; text-underline-offset: 2px; }
  a:hover { color: var(--cr); }

  /* ===== 顶栏（Topbar = 顶部导航栏）===== */
  .topbar {
    height: 56px;
    background: var(--ck); color: var(--cw);
    border-bottom: 4px solid var(--cr);
    display: flex; align-items: center; padding: 0 24px;
    gap: 24px; font-size: 14px; font-weight: 600;
    position: sticky; top: 0; z-index: 100;
  }
  .topbar-logo {
    display: flex; align-items: center; gap: 10px;
    text-decoration: none; color: var(--cw);
  }
  .topbar-logo .logo-mark {
    width: 30px; height: 30px;
    background: var(--cr);
    clip-path: polygon(50% 0%, 100% 50%, 50% 100%, 0% 50%);
    display: flex; align-items: center; justify-content: center;
    font-size: 10px; font-weight: 900; color: var(--white);
  }
  .topbar-logo .logo-text { font-size: 16px; font-weight: 900; letter-spacing: 0.08em; }
  .topbar-logo .logo-sub {
    font-size: 10px; color: rgba(245,240,232,0.35);
    font-family: var(--font-mono); letter-spacing: 0.06em;
  }

  .topbar-nav { display: flex; gap: 4px; align-items: center; }
  .topbar-nav a {
    color: rgba(245,240,232,0.55); text-decoration: none;
    padding: 6px 14px; font-size: 13px; font-weight: 700;
    border: 2px solid transparent; letter-spacing: 0.04em;
    transition: all 0.15s;
  }
  .topbar-nav a:hover, .topbar-nav a.active { color: var(--cw); }
  .topbar-nav a.active { border-bottom: 3px solid var(--cr); }

  .topbar-user { margin-left: auto; display: flex; align-items: center; gap: 12px; }
  .topbar-user .greeting { font-size: 13px; color: rgba(245,240,232,0.8); }
  .topbar-user .greeting span { color: var(--cy); font-weight: 700; }

  /* ===== 主内容区 ===== */
  .main { max-width: 1100px; margin: 0 auto; padding: 28px 20px 60px; }

  /* ===== 共用组件 ===== */

  /* 面板 — 白底黑框 + 红偏移影 */
  .panel {
    background: var(--white);
    border: 3px solid var(--ck);
    box-shadow: 5px 5px 0 0 var(--cr);
    margin-bottom: 18px;
  }
  .panel-header {
    padding: 14px 18px; border-bottom: 2px solid var(--ck);
    display: flex; align-items: center; gap: 12px;
    background: var(--ck); color: var(--cw);
  }
  .panel-title { font-size: 14px; font-weight: 800; letter-spacing: 0.06em; }
  .panel-title::before { content: '\25A0 '; color: var(--cr); }
  .panel-body { padding: 18px; }
  .panel-header-actions { margin-left: auto; display: flex; gap: 8px; }

  /* 按钮 */
  .btn {
    display: inline-flex; align-items: center; gap: 6px;
    padding: 8px 18px; font-size: 13px; font-weight: 700;
    border: 3px solid var(--ck); cursor: pointer;
    font-family: var(--font); white-space: nowrap;
    letter-spacing: 0.04em;
    transition: all 0.1s;
  }
  .btn-primary { background: var(--cr); color: var(--white); }
  .btn-primary:hover { background: #8B1A2B; }
  .btn-secondary { background: var(--cw); color: var(--ck); }
  .btn-secondary:hover { background: var(--cy); }
  .btn-ghost { background: transparent; color: var(--ck); border-color: transparent; }
  .btn-ghost:hover { background: var(--cy); }
  .btn-sm { padding: 3px 10px; font-size: 11px; border-width: 2px; }
  .btn:active { transform: translate(2px, 2px); }

  /* 表单 */
  .form-group { margin-bottom: 16px; }
  .form-label {
    display: block; font-size: 11px; font-weight: 800;
    color: var(--ck); margin-bottom: 6px;
    letter-spacing: 0.1em;
  }
  .form-label::before { content: '\25A0 '; color: var(--cr); font-size: 7px; }
  .form-row { display: flex; gap: 12px; }
  .form-row > * { flex: 1; }

  input, select {
    background: var(--cw);
    border: 3px solid var(--ck);
    padding: 10px 14px; font-size: 13px;
    color: var(--ck); outline: none; font-family: var(--font); width: 100%;
  }
  input:focus, select:focus { border-color: var(--cr); background: var(--white); }
  input::placeholder { color: #B0A89C; }
  select { cursor: pointer; appearance: none; }

  /* 表格 */
  table { width: 100%; border-collapse: collapse; font-size: 12px; }
  th {
    text-align: left; padding: 10px 12px;
    font-size: 10px; font-weight: 800; color: var(--cw);
    letter-spacing: 0.08em; background: var(--ck);
    border-bottom: 3px solid var(--cr);
  }
  td {
    padding: 12px; border-bottom: 1px solid var(--border);
    color: var(--text); background: var(--white);
  }
  tbody tr:hover td { background: var(--cy); }

  /* 徽章 */
  .badge {
    display: inline-flex; padding: 2px 8px; font-size: 10px; font-weight: 800;
    border: 2px solid var(--ck); letter-spacing: 0.04em;
  }
  .badge-info { background: var(--cb); color: var(--white); }
  .badge-success { background: var(--ck); color: var(--cy); }
  .badge-warning { background: var(--co); color: var(--white); }
  .badge-danger { background: var(--cr); color: var(--white); }

  /* 大号按钮 — hero 区域使用 */
  .btn-lg {
    padding: 14px 36px; font-size: 16px; font-weight: 900;
    letter-spacing: 0.08em;
  }
  .btn-link { background: transparent; border: none; color: var(--cb); cursor: pointer;
    text-decoration: underline; text-underline-offset: 2px; font-family: var(--font); font-size: 12px; }
  .btn-link:hover { color: var(--cr); }

  /* 空状态 */
  .empty-state {
    text-align: center; padding: 48px 24px; color: var(--text-dim);
  }
  .empty-state .title { font-size: 14px; font-weight: 800; color: var(--ck); margin-bottom: 4px; }
  .empty-state .desc { font-size: 12px; }

  /* Toast 提示 */
  .toast {
    position: fixed; top: 16px; right: 16px; z-index: 9999;
    padding: 10px 16px; border: 3px solid var(--ck);
    font-size: 12px; font-weight: 700;
    animation: toastIn 0.25s ease-out;
  }
  .toast-success { background: var(--ck); color: var(--cy); }
  .toast-error { background: var(--cr); color: var(--white); }
  @keyframes toastIn { from { opacity: 0; transform: translateX(20px); } to { opacity: 1; transform: translateX(0); } }

  /* Hero 横幅 — 首页大区块 */
  .hero {
    position: relative; text-align: center;
    padding: 64px 20px 44px;
    overflow: hidden;
  }
  /* 背景几何装饰：左上放射线（呼应后台登录页的「全国高铁网」母题） */
  .hero-geo {
    position: absolute; top: 0; left: 0; width: 60vw; height: 100%;
    z-index: 0; pointer-events: none; opacity: 0.07;
  }
  .hero-geo svg { width: 100%; height: 100%; }
  /* 背景右上大圆环 — 太阳/目标母题 */
  .hero-sun {
    position: absolute; top: -18vh; right: -10vw;
    width: 40vw; height: 40vw; max-width: 420px; max-height: 420px;
    border: 5px solid var(--cr); border-radius: 50%;
    z-index: 0; pointer-events: none; opacity: 0.14;
  }
  .hero-sun::after {
    content: '';
    position: absolute; top: -8%; left: -8%; width: 116%; height: 116%;
    border: 2px solid var(--cr); border-radius: 50%;
    animation: orbitSlow 60s linear infinite;
  }
  .hero > *:not(.hero-geo):not(.hero-sun) { position: relative; z-index: 1; }
  .hero-tagline {
    display: inline-block; margin-bottom: 20px;
    font-size: 10px; font-weight: 800; letter-spacing: 0.3em;
    color: var(--cr); border: 2px solid var(--ck); padding: 5px 14px 5px 18px;
    background: var(--white);
  }
  .hero h1 {
    font-size: 44px; font-weight: 900; letter-spacing: 0.04em;
    color: var(--ck); line-height: 1.15;
  }
  .hero h1 .accent {
    color: var(--cr); position: relative;
  }
  .hero h1 .accent::after {
    content: '';
    position: absolute; left: 0; right: 0; bottom: -4px; height: 6px;
    background: var(--cr); opacity: 0.22;
  }
  .hero p { margin-top: 16px; color: var(--text-dim); font-size: 16px; font-weight: 500; }

  /* 热门路线跑马灯（Marquee = 无缝横向滚动） */
  .hero-routes {
    margin-top: 32px;
    overflow: hidden; position: relative;
    border-top: 2px solid var(--border-solid);
    border-bottom: 2px solid var(--border-solid);
    padding: 12px 0; background: var(--white);
  }
  .hero-routes::before, .hero-routes::after {
    content: '';
    position: absolute; top: 0; bottom: 0; width: 60px; z-index: 1; pointer-events: none;
  }
  .hero-routes::before { left: 0; background: linear-gradient(to right, var(--cw), transparent); }
  .hero-routes::after { right: 0; background: linear-gradient(to left, var(--cw), transparent); }
  .hero-routes-track {
    display: inline-block; white-space: nowrap;
    animation: marquee 32s linear infinite;
  }
  .hero-routes-track:hover { animation-play-state: paused; }
  .hero-route {
    display: inline-flex; align-items: center; gap: 10px;
    margin: 0 26px; font-size: 12px; font-weight: 700;
    color: var(--text-dim); letter-spacing: 0.05em;
  }
  .hero-route .r-arrow { color: var(--cr); font-weight: 900; }
  .hero-route .r-dot {
    width: 5px; height: 5px; background: var(--ck); flex-shrink: 0;
  }
  @keyframes marquee {
    from { transform: translateX(0); }
    to   { transform: translateX(-50%); }
  }
  @keyframes orbitSlow {
    from { transform: rotate(0deg); }
    to   { transform: rotate(360deg); }
  }

  /* 余票数字特大显示 */
  .left-count {
    font-family: var(--font-mono); font-size: 18px; font-weight: 900;
    color: var(--cr);
  }
  .left-count.few { color: var(--co); }

  /* 底部 */
  .footer-bar {
    text-align: center; padding: 20px; color: var(--text-dim);
    font-size: 11px; border-top: 2px solid var(--border-solid); margin-top: 40px;
  }

  [v-cloak] { display: none; }

  /* ===== 登录弹窗（Modal = 模态弹窗）===== */
  .modal-overlay {
    position: fixed; top: 0; left: 0; width: 100%; height: 100%;
    background: rgba(26,26,26,0.6); z-index: 999;
    display: flex; align-items: center; justify-content: center;
  }
  .modal-box {
    background: var(--white);
    border: 3px solid var(--ck);
    box-shadow: 6px 6px 0 0 var(--cr);
    width: 400px; max-width: 90vw;
  }
  .modal-header {
    padding: 14px 18px;
    background: var(--ck); color: var(--cw);
    display: flex; align-items: center; justify-content: space-between;
  }
  .modal-title { font-size: 14px; font-weight: 800; letter-spacing: 0.06em; }
  .modal-title::before { content: '\25A0 '; color: var(--cr); }
  .modal-close {
    background: none; border: none; color: var(--cw);
    font-size: 22px; cursor: pointer; line-height: 1;
  }
  .modal-body { padding: 24px; }
  .modal-error {
    background: var(--cr); color: var(--white);
    padding: 8px 12px; font-size: 12px; font-weight: 700;
    border: 2px solid var(--ck); margin-bottom: 12px;
  }

  /* 登录方式切换（Toggle = 切换开关） */
  .toggle-row { display: flex; gap: 0; margin-bottom: 20px; }
  .toggle-btn {
    flex: 1; padding: 10px; font-size: 13px; font-weight: 700;
    font-family: var(--font); cursor: pointer;
    background: var(--cw); color: var(--text-dim);
    border: 3px solid var(--border-solid);
    transition: all 0.1s;
  }
  .toggle-btn:first-child { border-right: none; }
  .toggle-btn.active {
    background: var(--ck); color: var(--cy);
    border-color: var(--ck);
  }

  .btn:disabled { opacity: 0.4; cursor: not-allowed; }

  /* ===== AI 聊天悬浮窗 ===== */
  .chat-fab {
    position: fixed; bottom: 24px; right: 24px; z-index: 998;
    width: 56px; height: 56px;
    background: var(--ck); color: var(--cy);
    border: 3px solid var(--cr);
    cursor: pointer;
    display: flex; align-items: center; justify-content: center;
    box-shadow: 4px 4px 0 0 var(--cr);
    transition: all 0.15s;
  }
  .chat-fab svg { width: 26px; height: 26px; }
  .chat-fab:hover { background: var(--cr); color: var(--white); }
  .chat-fab:active { transform: translate(2px, 2px); box-shadow: 2px 2px 0 0 var(--cr); }
  /* 悬浮提示（Tooltip = 鼠标悬停提示） */
  .chat-fab .fab-tip {
    position: absolute; right: 64px; white-space: nowrap;
    background: var(--white); color: var(--ck);
    border: 2px solid var(--ck); box-shadow: 3px 3px 0 0 var(--cr);
    padding: 4px 10px; font-size: 11px; font-weight: 800; letter-spacing: 0.04em;
    opacity: 0; pointer-events: none; transform: translateX(6px);
    transition: all 0.15s;
  }
  .chat-fab:hover .fab-tip { opacity: 1; transform: translateX(0); }

  .chat-panel {
    position: fixed; bottom: 92px; right: 24px; z-index: 998;
    width: 380px; max-width: 90vw; height: 480px; max-height: 60vh;
    background: var(--white);
    border: 3px solid var(--ck);
    box-shadow: 6px 6px 0 0 var(--cr);
    display: flex; flex-direction: column;
  }
  .chat-panel-header {
    padding: 12px 16px;
    background: var(--ck); color: var(--cw);
    display: flex; align-items: center; justify-content: space-between;
    border-bottom: 2px solid var(--cr);
  }
  .chat-panel-title {
    font-size: 13px; font-weight: 800; letter-spacing: 0.04em;
  }
  .chat-panel-title::before { content: '\25A0 '; color: var(--cy); }

  .chat-messages {
    flex: 1; overflow-y: auto; padding: 12px;
    display: flex; flex-direction: column; gap: 8px;
  }
  .chat-msg {
    max-width: 85%; padding: 8px 12px;
    font-size: 12px; line-height: 1.5;
    border: 2px solid var(--ck);
    word-break: break-word;
  }
  .chat-msg.user {
    align-self: flex-end;
    background: var(--ck); color: var(--cw);
  }
  .chat-msg.ai {
    align-self: flex-start;
    background: var(--cw); color: var(--ck);
  }
  .chat-msg.ai.streaming { border-color: var(--cr); }

  .chat-input-row {
    display: flex; gap: 0;
    border-top: 2px solid var(--ck);
    padding: 8px;
  }
  .chat-input-row input {
    flex: 1; border-right: none;
  }
  .chat-input-row input:focus { border-right: none; }
  .chat-input-row .btn { flex-shrink: 0; }

	  /* ===== 实名认证标识 ===== */
	  .verify-badge {
	    font-size: 11px; font-weight: 800; padding: 2px 8px;
	    border: 2px solid; letter-spacing: 0.04em; white-space: nowrap;
	  }
	  .verify-badge.unverified {
	    color: var(--co); border-color: var(--co); cursor: pointer;
	  }
	  .verify-badge.unverified:hover { background: var(--co); color: var(--white); }
	  .verify-badge.verified {
	    color: #4caf50; border-color: #4caf50;
	  }
  /* ===== 响应式适配（移动端 / 窄屏）===== */
  @media (max-width: 760px) {
    .topbar { flex-wrap: wrap; height: auto; padding: 10px 14px; gap: 10px; }
    .topbar-user { margin-left: 0; width: 100%; justify-content: flex-end; }
    .form-row { flex-direction: column; gap: 0; }
    .hero { padding: 40px 16px 28px; }
    .hero h1 { font-size: 30px; }
    .hero-sun { display: none; }
    .main { padding: 16px 12px 48px; }
    .chat-panel { width: calc(100vw - 32px); right: 16px; bottom: 88px; height: 60vh; }
    .modal-box { width: calc(100vw - 32px); }
  }
</style>
