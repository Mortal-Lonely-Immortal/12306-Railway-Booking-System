<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%--
  page.jsp — 分页组件 (Pagination = 分页器)
  使用方式：在列表页面底部 <jsp:include page="../common/page.jsp" />
  需要当前页面设置以下 request attributes：
    currentPage  当前页码 (int)
    totalPages   总页数   (int)
    totalCount   总条数   (int)
    pageSize     每页条数 (int)
--%>
<%
  int currentPage = 1, totalPages = 1, totalCount = 0, pageSize = 10;
  Object cp = request.getAttribute("currentPage");
  if (cp instanceof Integer) currentPage = (Integer) cp; else if (cp != null) currentPage = Integer.parseInt(cp.toString());
  Object tp = request.getAttribute("totalPages");
  if (tp instanceof Integer) totalPages = (Integer) tp; else if (tp != null) totalPages = Integer.parseInt(tp.toString());
  Object tc = request.getAttribute("totalCount");
  if (tc instanceof Integer) totalCount = (Integer) tc; else if (tc != null) totalCount = Integer.parseInt(tc.toString());
  Object ps = request.getAttribute("pageSize");
  if (ps instanceof Integer) pageSize = (Integer) ps; else if (ps != null) pageSize = Integer.parseInt(ps.toString());

  if (totalPages < 1) totalPages = 1;
  int pageStart = Math.max(1, currentPage - 2);
  int pageEnd   = Math.min(totalPages, currentPage + 2);
%>
<style>
  .pagination {
    display: flex; align-items: center; justify-content: space-between;
    padding: 12px 0; margin-top: 16px; font-size: 13px; color: var(--text-dim);
  }
  .pagination-pages { display: flex; gap: 4px; align-items: center; }
  .page-btn {
    display: inline-flex; align-items: center; justify-content: center;
    min-width: 28px; height: 28px; 
    background: transparent; color: var(--text-dim); border: none;
    font-size: 13px; font-weight: 500; cursor: pointer; font-family: var(--font-display);
    transition: all 0.15s ease-out;
  }
  .page-btn:hover { background: var(--cw); color: var(--text); }
  .page-btn.active { background: var(--cr-dim); color: var(--cr); font-weight: 600; }
  .page-btn.disabled { opacity: 0.3; cursor: not-allowed; pointer-events: none; }
  .page-info { font-size: 12px; color: var(--text-dim); }
  .page-info strong { color: var(--text-dim); font-weight: 600; }
</style>
<div class="pagination">
  <div class="page-info">
    共 <strong><%= totalCount %></strong> 条 &middot; 第 <strong><%= currentPage %></strong> / <%= totalPages %> 页
  </div>
  <div class="pagination-pages">
    <button class="page-btn <%= currentPage <= 1 ? "disabled" : "" %>" onclick="goPage(1)" title="First">&laquo;</button>
    <button class="page-btn <%= currentPage <= 1 ? "disabled" : "" %>" onclick="goPage(<%= currentPage - 1 %>)" title="Previous">&lsaquo;</button>
    <% for (int i = pageStart; i <= pageEnd; i++) { %>
      <button class="page-btn <%= i == currentPage ? "active" : "" %>" onclick="goPage(<%= i %>)"><%= i %></button>
    <% } %>
    <button class="page-btn <%= currentPage >= totalPages ? "disabled" : "" %>" onclick="goPage(<%= currentPage + 1 %>)" title="Next">&rsaquo;</button>
    <button class="page-btn <%= currentPage >= totalPages ? "disabled" : "" %>" onclick="goPage(<%= totalPages %>)" title="Last">&raquo;</button>
  </div>
</div>
<script>
  function goPage(page) {
    var url = new URL(window.location.href);
    url.searchParams.set('pageNo', page);
    window.location.href = url.toString();
  }
</script>
