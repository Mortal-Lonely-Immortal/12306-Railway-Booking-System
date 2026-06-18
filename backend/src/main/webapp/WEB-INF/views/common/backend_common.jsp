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
    苏式构成主义 × 中国高铁精神 — 全局样式
    配色：中国红 #C41E3A / 米白 #F5F0E8 / 青蓝 #2B5F8A / 炭黑 #1A1A1A
    点缀：暖橙 #E8833A / 浅黄 #F0D78C
    原则：零渐变、硬轮廓线、几何解构、丝网印刷质感
  */

  :root {
    --cr: #C41E3A;      /* china-red   中国红 — 关键操作、强调 */
    --cr-dim: rgba(196,30,58,0.14);
    --cw: #F5F0E8;      /* cream-white 米白 — 页面底色、卡片背景 */
    --cb: #2B5F8A;      /* cyan-blue   青蓝 — 次强调、信息标识 */
    --ck: #1A1A1A;      /* charcoal    炭黑 — 文字、边框、图标 */
    --co: #E8833A;      /* warm-orange 暖橙 — 点缀高亮 */
    --cy: #F0D78C;      /* light-yellow浅黄 — 浅色点缀 */
    --white: #FFFFFF;   /* 纯白 — 卡片表面 */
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

  ::-webkit-scrollbar { width: 5px; height: 5px; }
  ::-webkit-scrollbar-track { background: var(--cw); }
  ::-webkit-scrollbar-thumb { background: var(--text-dim); }

  /* ===== 布局 ===== */
  .layout { display: flex; height: 100vh; overflow: hidden; }

  /* ---- 侧边栏 — 构成主义硬边面板 ---- */
  .sidebar {
    width: 230px; min-width: 230px; height: 100vh;
    background: var(--ck); color: var(--cw);
    display: flex; flex-direction: column;
    border-right: 4px solid var(--cr);
  }
  .sidebar-logo {
    padding: 20px 16px;
    border-bottom: 2px solid rgba(245,240,232,0.15);
    display: flex; align-items: center; gap: 10px;
  }
  .sidebar-logo .logo-mark {
    width: 32px; height: 32px;
    background: var(--cr);
    clip-path: polygon(50% 0%, 100% 50%, 50% 100%, 0% 50%);
    display: flex; align-items: center; justify-content: center;
    font-size: 11px; font-weight: 900; color: var(--white);
  }
  .sidebar-logo .logo-text { font-size: 14px; font-weight: 900; letter-spacing: 0.06em; }
  .sidebar-logo .logo-ver {
    font-size: 10px; color: rgba(245,240,232,0.4); font-family: var(--font-mono);
    margin-left: auto; border: 1px solid rgba(245,240,232,0.2); padding: 2px 6px;
  }

  .nav-section { padding: 12px 10px 4px; }
  .nav-section-title {
    font-size: 10px; font-weight: 700; color: rgba(245,240,232,0.35);
    letter-spacing: 0.12em; padding: 0 8px 8px;
  }
  .nav-section-title::before { content: '■ '; color: var(--cr); font-size: 7px; }

  .nav-item {
    display: flex; align-items: center; gap: 10px;
    padding: 8px 12px; margin-bottom: 2px;
    color: rgba(245,240,232,0.6); font-size: 13px; font-weight: 600;
    cursor: pointer; text-decoration: none;
    border: 2px solid transparent;
    transition: all 0.15s;
  }
  .nav-item:hover { color: var(--cw); background: rgba(196,30,58,0.25); border-color: transparent; }
  .nav-item.active { color: var(--cw); background: var(--cr); border: 2px solid var(--cr); }
  .nav-item .nav-icon { width: 16px; height: 16px; flex-shrink: 0; }
  .nav-item.active .nav-icon, .nav-item:hover .nav-icon { opacity: 1; }
  .nav-spacer { flex: 1; }

  .nav-footer { padding: 12px; border-top: 2px solid rgba(245,240,232,0.15); }
  .nav-user { display: flex; align-items: center; gap: 10px; padding: 6px; }
  .nav-user-avatar {
    width: 30px; height: 30px; background: var(--cr); color: var(--white);
    display: flex; align-items: center; justify-content: center;
    font-size: 13px; font-weight: 800;
  }
  .nav-user-name { font-size: 13px; font-weight: 700; }
  .nav-user-role { font-size: 10px; color: rgba(245,240,232,0.4); }

  /* ---- 主内容区 ---- */
  .main { flex: 1; display: flex; flex-direction: column; overflow: hidden; }

  /* 顶栏 — 铁轨横条 */
  .topbar {
    height: 44px; min-height: 44px;
    background: var(--white);
    border-bottom: 3px solid var(--ck);
    display: flex; align-items: center; padding: 0 20px; gap: 16px;
    font-size: 13px; font-weight: 600;
  }
  .topbar-breadcrumb { color: var(--text-dim); }
  .topbar-breadcrumb .current { color: var(--cr); font-weight: 700; }
  .topbar-actions { margin-left: auto; display: flex; gap: 8px; align-items: center; }
  .topbar-kbd {
    font-family: var(--font-mono); font-size: 10px; color: var(--text-dim);
    border: 2px solid var(--ck); padding: 2px 8px;
  }
  .topbar-search {
    display: flex; align-items: center; gap: 6px;
    border: 2px solid var(--ck); padding: 4px 10px; font-size: 12px; color: var(--text-dim);
  }
  .topbar-search input {
    border: none; background: transparent; outline: none;
    color: var(--ck); font-size: 12px; font-family: var(--font);
  }

  .main-content { flex: 1; overflow-y: auto; padding: 20px; background: var(--cw); }

  /* ===== 共用组件 ===== */

  /* 面板 — 白底黑框 + 红偏移影（套色误差） */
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
  .panel-title::before { content: '■ '; color: var(--cr); }
  .panel-body { padding: 18px; }
  .panel-header-actions { margin-left: auto; display: flex; gap: 8px; }

  /* 按钮 — 硬边矩形，无圆角 */
  .btn {
    display: inline-flex; align-items: center; gap: 6px;
    padding: 6px 14px; font-size: 12px; font-weight: 700;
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
  .btn-danger { background: var(--co); color: var(--white); }
  .btn-danger:hover { background: #C96D1E; }
  .btn-sm { padding: 3px 8px; font-size: 11px; border-width: 2px; }
  .btn-xs { padding: 2px 6px; font-size: 10px; border-width: 2px; }
  .btn:active { transform: translate(2px, 2px); }

  /* 表单 */
  .form-group { margin-bottom: 16px; }
  .form-label {
    display: block; font-size: 11px; font-weight: 800;
    color: var(--ck); margin-bottom: 6px;
    letter-spacing: 0.1em;
  }
  .form-label::before { content: '■ '; color: var(--cr); font-size: 7px; }
  .form-row { display: flex; gap: 12px; }
  .form-row > * { flex: 1; }

  input, select, textarea {
    background: var(--cw);
    border: 3px solid var(--ck);
    padding: 8px 12px; font-size: 13px;
    color: var(--ck); outline: none; font-family: var(--font); width: 100%;
  }
  input:focus, select:focus, textarea:focus { border-color: var(--cr); background: var(--white); }
  input::placeholder, textarea::placeholder { color: #B0A89C; }
  select { cursor: pointer; appearance: none; }
  select option { background: var(--white); color: var(--ck); }

  /* 表格 */
  table { width: 100%; border-collapse: collapse; font-size: 12px; }
  th {
    text-align: left; padding: 10px 12px;
    font-size: 10px; font-weight: 800; color: var(--cw);
    letter-spacing: 0.08em; background: var(--ck);
    border-bottom: 3px solid var(--cr);
  }
  td {
    padding: 10px 12px; border-bottom: 1px solid var(--border);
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

  /* 空状态 */
  .empty-state {
    text-align: center; padding: 48px 24px; color: var(--text-dim);
  }
  .empty-state .title { font-size: 14px; font-weight: 800; color: var(--ck); margin-bottom: 4px; }
  .empty-state .desc { font-size: 12px; }

  /* Toast */
  .toast {
    position: fixed; top: 16px; right: 16px; z-index: 9999;
    padding: 10px 16px; border: 3px solid var(--ck);
    font-size: 12px; font-weight: 700;
    animation: toastIn 0.25s ease-out;
  }
  .toast-success { background: var(--ck); color: var(--cy); }
  .toast-error { background: var(--cr); color: var(--white); }
  @keyframes toastIn { from { opacity: 0; transform: translateX(20px); } to { opacity: 1; transform: translateX(0); } }

  /* 模态框 — 无圆角 + 红偏移影 */
  .modal-overlay {
    position: fixed; inset: 0; background: rgba(26,26,26,0.6); z-index: 1000;
    display: flex; align-items: center; justify-content: center;
  }
  .modal {
    background: var(--white); border: 3px solid var(--ck);
    box-shadow: 6px 6px 0 0 var(--cr);
    width: 500px; max-height: 80vh; overflow-y: auto;
  }
  .modal-header {
    padding: 14px 18px; border-bottom: 2px solid var(--ck);
    display: flex; align-items: center; background: var(--ck); color: var(--cw);
  }
  .modal-title { font-size: 14px; font-weight: 800; letter-spacing: 0.06em; }
  .modal-title::before { content: '■ '; color: var(--cr); }
  .modal-close { margin-left: auto; cursor: pointer; font-size: 20px; font-weight: 900; }
  .modal-body { padding: 20px; }
  .modal-footer {
    padding: 12px 18px; border-top: 2px solid var(--ck);
    display: flex; justify-content: flex-end; gap: 8px;
  }

  /* 辅助类 */
  .type-badge {
    font-family: var(--font-mono); font-size: 10px; font-weight: 800;
    padding: 2px 8px; border: 2px solid var(--ck);
    color: var(--ck); background: var(--cy);
  }
  .table-actions { display: flex; gap: 4px; }

  [v-cloak] { display: none; }
</style>
