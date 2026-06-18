<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ include file="common/backend_common.jsp" %>
<style>
  body {
    display: flex; align-items: center; justify-content: center; min-height: 100vh;
    background: var(--cw); text-align: center;
  }
  .err-scene { position: relative; }
  /* 背景装饰大三角 */
  .err-scene::before {
    content: '';
    position: fixed; top: 50%; left: 50%; transform: translate(-50%, -50%);
    width: 0; height: 0;
    border-left: 180px solid transparent;
    border-right: 180px solid transparent;
    border-bottom: 300px solid rgba(196,30,58,0.06);
    z-index: 0; pointer-events: none;
  }
  .err-code { font-size: 96px; font-weight: 900; color: var(--cr); letter-spacing: -0.02em; position: relative; z-index: 1; }
  .err-title { font-size: 22px; font-weight: 800; color: var(--ck); margin-top: 12px; position: relative; z-index: 1; }
  .err-desc { font-size: 13px; color: var(--text-dim); margin-top: 6px; margin-bottom: 28px; position: relative; z-index: 1; }
  .err-foot { position: fixed; bottom: 0; left: 0; right: 0; height: 5px; background: var(--cr); }
</style>

<div class="err-scene">
  <div class="err-code">500</div>
  <div class="err-title">信 号 中 断</div>
  <div class="err-desc">调度系统遭遇异常，工程师正在抢修</div>
  <a href="/admin/index.page" class="btn btn-primary">重连调度台</a>
</div>
<div class="err-foot"></div>
