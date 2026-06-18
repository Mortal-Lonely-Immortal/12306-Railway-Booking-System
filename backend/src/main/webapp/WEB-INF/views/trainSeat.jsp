<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ include file="common/backend_common.jsp" %>
<style>
  .search-bar { display: flex; gap: 10px; align-items: center; flex-wrap: wrap; margin-bottom: 16px; }
  .search-bar input, .search-bar select { width: 130px; }
  .table-actions { display: flex; gap: 6px; }
  .status-badge { font-family: var(--font-mono); font-size: 11px; }
</style>

<div id="app" v-cloak>
  <div class="panel">
    <div class="panel-header">
      <div class="panel-title">座位管理</div>
      <div class="panel-header-actions">
        <div class="search-bar" style="margin:0">
          <input v-model="filters.ticket" @change="pageNo=1;search()" placeholder="乘车日期...">
          <select v-model.number="filters.status" @change="pageNo=1;search()">
            <option :value="null">全部状态</option>
            <option :value="0">空闲</option>
            <option :value="1">已售</option>
            <option :value="2">锁定</option>
          </select>
          <input v-model.number="filters.carriageNum" @change="pageNo=1;search()" placeholder="车厢...">
          <input v-model.number="filters.rowNum" @change="pageNo=1;search()" placeholder="排...">
          <input v-model.number="filters.seatNum" @change="pageNo=1;search()" placeholder="座...">
          <input v-model.number="filters.trainNumberId" @change="pageNo=1;search()" placeholder="车次ID..." style="width:100px">
        </div>
      </div>
    </div>
    <div class="panel-body" style="padding:0">
      <table>
        <thead>
          <tr><th>ID</th><th>车票日期</th><th>车次</th><th>等级</th><th>位置</th><th>出发</th><th>到达</th><th>票价</th><th>状态</th><th style="width:100px">操作</th></tr>
        </thead>
        <tbody>
          <tr v-for="item in pagedList" :key="item.id">
            <td style="color:var(--text-dim);font-family:var(--font-mono);font-size:12px">{{ item.id }}</td>
            <td style="font-family:var(--font-mono);font-size:12px">{{ item.ticket }}</td>
            <td style="font-weight:500">{{ item.trainNumber || 'ID:' + item.trainNumberId }}</td>
            <td><span class="badge badge-info" style="font-family:var(--font-mono)">Lv.{{ item.seatLevel }}</span></td>
            <td style="font-family:var(--font-mono);font-size:12px;color:var(--text-dim)">{{ item.carriageNumber }}车厢 {{ item.rowNumber }}排 {{ item.seatNumber }}座</td>
            <td>{{ item.fromStation || item.fromStationId }}</td>
            <td>{{ item.toStation || item.toStationId }}</td>
            <td style="font-family:var(--font-mono)">&yen;{{ item.money }}</td>
            <td>
              <span v-if="item.status===0" class="badge badge-success status-badge">空闲</span>
              <span v-else-if="item.status===1" class="badge badge-danger status-badge">已售</span>
              <span v-else class="badge badge-warning status-badge">锁定</span>
            </td>
            <td>
              <button v-if="item.status===1 || item.status===2" class="btn btn-ghost btn-xs" @click="releaseSeat(item)">释放</button>
            </td>
          </tr>
          <tr v-if="list.length === 0">
            <td colspan="10"><div class="empty-state"><div class="title">未找到座位</div><div class="desc">请设置筛选条件后搜索，或先生成座位数据</div></div></td>
          </tr>
        </tbody>
      </table>
      <%@ include file="common/vue_pagination.jsp" %>
    </div>
  </div>
</div>

<script>
  var app;
  document.addEventListener('DOMContentLoaded', function(){
    app = Vue.createApp({
      data: function(){ return {
        list: [], total: 0, pageNo: 1, pageSize: 15,
        filters: { ticket: '', status: null, carriageNum: null, rowNum: null, seatNum: null, trainNumberId: null }
      }},
      computed: {
        totalPages: function() { return Math.max(1, Math.ceil(this.total / this.pageSize)); },
        pagedList: function() { return this.list; },
        visiblePages: function() {
          var tp = this.totalPages, pn = this.pageNo;
          var s = Math.max(1, pn - 2), e = Math.min(tp, pn + 2);
          var arr = []; for (var i = s; i <= e; i++) arr.push(i); return arr;
        }
      },
      methods: {
        search: function(){
          var self = this;
          var params = new URLSearchParams();
          params.append('pageNo', this.pageNo);
          params.append('pageSize', this.pageSize);
          for (var k in this.filters) { if (this.filters[k] != null && this.filters[k] !== '') params.append(k, this.filters[k]); }
          var url = '/admin/train/seat/search.json';
          if (params.toString()) url += '?' + params.toString();
          fetch(url).then(function(r){ return r.json(); }).then(function(d){
            if (d.ret) {
              self.list = d.data && d.data.data || d.data || [];
              self.total = d.data && d.data.total || 0;
            }
          });
        },
        goPage: function(n) {
          if (n < 1 || n > this.totalPages) return;
          this.pageNo = n;
          this.search();
        },
        releaseSeat: function(item){
          if (confirm('确定释放座位 #' + item.id + '？')) {
            fetch('/admin/train/seat/publish.json?trainNumber=&trainSeatIds=' + item.id, { method: 'POST' }).then(function(r){ return r.json(); }).then(function(d){
              if (d.ret) { app.search(); }
            });
          }
        }
      },
      mounted: function(){ this.search(); }
    }).mount('#app');
  });
</script>
