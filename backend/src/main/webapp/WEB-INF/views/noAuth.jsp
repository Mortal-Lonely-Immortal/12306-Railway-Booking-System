<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ include file="common/backend_common.jsp" %>
<style>
  body {
    display: flex; align-items: center; justify-content: center; min-height: 100vh;
    background: var(--cw); text-align: center;
  }
  .err-scene { position: relative; }
  .err-scene::before {
    content: '';
    position: fixed; top: 50%; left: 50%; transform: translate(-50%, -50%);
    width: 280px; height: 280px;
    border: 5px solid var(--co);
    opacity: 0.12;
    z-index: 0; pointer-events: none;
  }
  .err-code { font-size: 96px; font-weight: 900; color: var(--co); letter-spacing: -0.02em; position: relative; z-index: 1; }
  .err-title { font-size: 22px; font-weight: 800; color: var(--ck); margin-top: 12px; position: relative; z-index: 1; }
  .err-desc { font-size: 13px; color: var(--text-dim); margin-top: 6px; margin-bottom: 28px; position: relative; z-index: 1; }
</style>

<div class="err-scene">
  <div class="err-code">403</div>
  <div class="err-title">越 界 通 行</div>
  <div class="err-desc">您未持有本区段的通行许可</div>
  <a href="/login.page" class="btn btn-primary">持证进站</a>
</div>
