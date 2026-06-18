<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%--
  vue_pagination.jsp — Vue 3 CDN 分页控件 (Pagination = 分页控件)

  使用方式（在列表页面底部 include）：
    <%@ include file="common/vue_pagination.jsp" %>

  需要在 Vue app 中提供以下字段（data 或 computed 均可）：
    pageNo: 1,  pageSize: 15,  total: N,
    // total 可以是 data 属性（服务端分页时）或 computed 属性（客户端分页时 = filteredList.length）

  需要在 Vue app 的 computed 中提供：
    totalPages: function() { return Math.max(1, Math.ceil(this.total / this.pageSize)); },
    pagedList: function() { ... },  // 客户端分页：slice filteredList；服务端分页：直接 return list
    visiblePages: function() { ... }

  需要在 Vue app 的 methods 中提供：
    goPage: function(n) {
      if (n < 1 || n > this.totalPages) return;
      this.pageNo = n;
      // 服务端分页需追加 this.search();
    }

  需要在表格的 v-for 中使用 pagedList：
    v-for="item in pagedList"
--%>
<div class="pagination-bar" v-if="total > pageSize">
  <div class="pagination-info">共 <strong>{{ total }}</strong> 条 &middot; 第 <strong>{{ pageNo }}</strong> / {{ totalPages }} 页</div>
  <div class="pagination-btns">
    <button class="page-btn" :class="{ disabled: pageNo <= 1 }" @click="goPage(1)">&laquo;</button>
    <button class="page-btn" :class="{ disabled: pageNo <= 1 }" @click="goPage(pageNo - 1)">&lsaquo;</button>
    <button v-for="p in visiblePages" :key="p"
      class="page-btn" :class="{ active: p === pageNo }" @click="goPage(p)">{{ p }}</button>
    <button class="page-btn" :class="{ disabled: pageNo >= totalPages }" @click="goPage(pageNo + 1)">&rsaquo;</button>
    <button class="page-btn" :class="{ disabled: pageNo >= totalPages }" @click="goPage(totalPages)">&raquo;</button>
  </div>
</div>

<style>
  .pagination-bar {
    display: flex; align-items: center; justify-content: space-between;
    padding: 12px 18px; border-top: 2px solid var(--ck);
    font-size: 12px; color: var(--text-dim);
  }
  .pagination-info strong { color: var(--text); font-weight: 700; }
  .pagination-btns { display: flex; gap: 4px; align-items: center; }
  .page-btn {
    display: inline-flex; align-items: center; justify-content: center;
    min-width: 30px; height: 30px;
    background: var(--white); color: var(--ck);
    border: 2px solid var(--ck); cursor: pointer;
    font-size: 12px; font-weight: 700; font-family: var(--font);
    transition: all 0.1s;
  }
  .page-btn:hover { background: var(--cy); }
  .page-btn.active { background: var(--cr); color: var(--white); border-color: var(--cr); }
  .page-btn.disabled { opacity: 0.25; cursor: not-allowed; pointer-events: none; }
</style>
