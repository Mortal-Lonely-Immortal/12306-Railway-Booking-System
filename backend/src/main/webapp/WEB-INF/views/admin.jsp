<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ include file="common/backend_common.jsp" %>
<div id="app" class="layout">
  <!-- Sidebar -->
  <aside class="sidebar">
    <div class="sidebar-logo">
      <div class="logo-mark"></div>
      <div class="logo-text">NEXT 12306</div>
      <div class="logo-ver">v1.0</div>
    </div>
    <div class="nav-section">
      <div class="nav-section-title">概览</div>
      <a href="/welcome.page" target="contentFrame" class="nav-item active" onclick="setActive(this)">
        <svg class="nav-icon" viewBox="0 0 16 16" fill="none"><rect x="1.5" y="1.5" width="5.5" height="5.5" rx="1.5" stroke="currentColor"/><rect x="9" y="1.5" width="5.5" height="5.5" rx="1.5" stroke="currentColor"/><rect x="1.5" y="9" width="5.5" height="5.5" rx="1.5" stroke="currentColor"/><rect x="9" y="9" width="5.5" height="5.5" rx="1.5" stroke="currentColor"/></svg>
        仪表盘
      </a>
    </div>
    <div class="nav-section">
      <div class="nav-section-title">车次管理</div>
      <a href="/admin/train/city/list.page" target="contentFrame" class="nav-item" onclick="setActive(this)">
        <svg class="nav-icon" viewBox="0 0 16 16" fill="none"><path d="M2 4h2l1.5 5h6l1.5-5h2M4 12h8" stroke="currentColor" stroke-linecap="round"/></svg>
        城市管理
        <kbd class="topbar-kbd" style="margin-left:auto">1</kbd>
      </a>
      <a href="/admin/train/station/list.page" target="contentFrame" class="nav-item" onclick="setActive(this)">
        <svg class="nav-icon" viewBox="0 0 16 16" fill="none"><rect x="2" y="2" width="12" height="12" rx="2" stroke="currentColor"/><line x1="8" y1="2" x2="8" y2="14" stroke="currentColor"/></svg>
        车站管理
        <kbd class="topbar-kbd" style="margin-left:auto">2</kbd>
      </a>
      <a href="/admin/train/number/list.page" target="contentFrame" class="nav-item" onclick="setActive(this)">
        <svg class="nav-icon" viewBox="0 0 16 16" fill="none"><path d="M4 2h8v3l-2 3 2 3v3H4v-3l2-3-2-3V2z" stroke="currentColor"/></svg>
        车次列表
        <kbd class="topbar-kbd" style="margin-left:auto">3</kbd>
      </a>
      <a href="/admin/train/number/numberDetail/list.page" target="contentFrame" class="nav-item" onclick="setActive(this)">
        <svg class="nav-icon" viewBox="0 0 16 16" fill="none"><circle cx="3" cy="8" r="1.5" stroke="currentColor"/><line x1="4.5" y1="8" x2="11.5" y2="8" stroke="currentColor"/><circle cx="13" cy="8" r="1.5" stroke="currentColor"/></svg>
        车次详情
        <kbd class="topbar-kbd" style="margin-left:auto">4</kbd>
      </a>
      <a href="/admin/train/seat/list.page" target="contentFrame" class="nav-item" onclick="setActive(this)">
        <svg class="nav-icon" viewBox="0 0 16 16" fill="none"><rect x="1.5" y="2" width="2.5" height="12" rx="1" stroke="currentColor"/><rect x="6" y="2" width="4" height="12" rx="1" stroke="currentColor"/><rect x="12" y="2" width="2.5" height="12" rx="1" stroke="currentColor"/></svg>
        座位管理
        <kbd class="topbar-kbd" style="margin-left:auto">5</kbd>
      </a>
    </div>
    <div class="nav-section">
      <div class="nav-section-title">用户管理</div>
      <a href="/admin/train/traveller/list.page" target="contentFrame" class="nav-item" onclick="setActive(this)">
        <svg class="nav-icon" viewBox="0 0 16 16" fill="none"><circle cx="6" cy="4.5" r="2.5" stroke="currentColor"/><path d="M1.5 14c0-2.5 2-4.5 4.5-4.5s4.5 2 4.5 4.5" stroke="currentColor" stroke-linecap="round"/></svg>
        乘客管理
        <kbd class="topbar-kbd" style="margin-left:auto">6</kbd>
      </a>
      <a href="/admin/train/user/list.page" target="contentFrame" class="nav-item" onclick="setActive(this)">
        <svg class="nav-icon" viewBox="0 0 16 16" fill="none"><circle cx="8" cy="4.5" r="2.5" stroke="currentColor"/><path d="M2.5 14c0-3 2.5-5 5.5-5s5.5 2 5.5 5" stroke="currentColor" stroke-linecap="round"/></svg>
        用户管理
        <kbd class="topbar-kbd" style="margin-left:auto">7</kbd>
      </a>
    </div>
    <div class="nav-spacer"></div>
    <div class="nav-footer">
      <div class="nav-user">
        <div class="nav-user-avatar">A</div>
        <div class="nav-user-info">
          <div class="nav-user-name">admin</div>
          <div class="nav-user-role">管理员</div>
        </div>
        <a href="/logout.page" class="btn btn-ghost btn-sm" title="退出登录">
          <svg width="14" height="14" viewBox="0 0 16 16" fill="none"><path d="M6 2H3a1 1 0 00-1 1v10a1 1 0 001 1h3M11 11l3-3-3-3M14 8H6" stroke="currentColor" stroke-linecap="round" stroke-linejoin="round"/></svg>
        </a>
      </div>
    </div>
  </aside>

  <!-- Main Content -->
  <div class="main">
    <header class="topbar">
      <div class="topbar-breadcrumb">后台管理 <span>/</span> <span class="current">仪表盘</span></div>
      <div class="topbar-search">
        <svg width="14" height="14" viewBox="0 0 16 16" fill="none"><circle cx="7" cy="7" r="4.5" stroke="currentColor"/><line x1="10.5" y1="10.5" x2="14" y2="14" stroke="currentColor" stroke-linecap="round"/></svg>
        <input type="text" placeholder="快速搜索..." @keydown.esc="$event.target.blur()" @focus="$event.target.select()">
      </div>
      <div class="topbar-actions">
        <kbd class="topbar-kbd">Ctrl+K</kbd>
        <a href="/logout.page" class="btn btn-ghost btn-sm">退出登录</a>
      </div>
    </header>
    <div class="main-content">
      <iframe name="contentFrame" src="/welcome.page"
        style="width:100%;height:100%;border:none;"
        onload="updateBreadcrumb(this)">
      </iframe>
    </div>
  </div>
</div>

<script>
  function setActive(el) {
    document.querySelectorAll('.nav-item').forEach(i => i.classList.remove('active'));
    el.classList.add('active');
  }
  function updateBreadcrumb(frame) {
    try {
      var title = frame.contentDocument.title || 'Dashboard';
      var bc = document.querySelector('.topbar-breadcrumb .current');
      if (bc) bc.textContent = title;
    } catch(e) {}
  }
</script>
