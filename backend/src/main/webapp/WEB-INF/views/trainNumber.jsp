<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ include file="common/backend_common.jsp" %>
<style>
  .search-bar { display: flex; gap: 10px; align-items: center; flex-wrap: wrap; margin-bottom: 16px; }
  .search-bar input, .search-bar select { width: 160px; }
  .table-actions { display: flex; gap: 6px; }
  .type-badge { font-family: var(--font-mono); font-size: 11px; padding: 2px 8px; border-radius: 4px; background: var(--cr-dim); color: var(--cr); }
</style>

<div id="app" v-cloak>
  <div class="panel">
    <div class="panel-header">
      <div class="panel-title">车次管理</div>
      <div class="panel-header-actions">
        <div class="search-bar" style="margin:0">
          <input v-model="searchText" @input="pageNo=1" placeholder="搜索...">
        </div>
        <button class="btn btn-primary btn-sm" @click="openAdd">+ 新增车次</button>
      </div>
    </div>
    <div class="panel-body" style="padding:0">
      <table>
        <thead>
          <tr><th>ID</th><th>车次编号</th><th>类型</th><th>出发</th><th>到达</th><th>座位数</th><th style="width:120px">操作</th></tr>
        </thead>
        <tbody>
          <tr v-for="item in pagedList" :key="item.id">
            <td style="color:var(--text-dim);font-family:var(--font-mono);font-size:12px">{{ item.id }}</td>
            <td style="font-weight:600;color:var(--text)">{{ item.name }}</td>
            <td><span class="type-badge">{{ item.trainType }}</span></td>
            <td>{{ item.fromStation }}</td>
            <td>{{ item.toStation }}</td>
            <td style="font-family:var(--font-mono)">{{ item.seatNum }}</td>
            <td>
              <div class="table-actions">
                <button class="btn btn-ghost btn-xs" @click="openEdit(item)">编辑</button>
                <button class="btn btn-ghost btn-xs" style="color:var(--cr)" @click="confirmDelete(item)">删除</button>
              </div>
            </td>
          </tr>
          <tr v-if="filteredList.length === 0">
            <td colspan="7"><div class="empty-state"><div class="title">未找到车次</div><div class="desc">点击"+ 新增车次"创建一个</div></div></td>
          </tr>
        </tbody>
      </table>
      <%@ include file="common/vue_pagination.jsp" %>
    </div>
  </div>

  <div class="modal-overlay" v-if="showModal" @click.self="showModal=false">
    <div class="modal">
      <div class="modal-header">
        <div class="modal-title">{{ editing ? '编辑车次' : '新增车次' }}</div>
        <span class="modal-close" @click="showModal=false">&times;</span>
      </div>
      <div class="modal-body">
        <div class="form-row">
          <div class="form-group">
            <label class="form-label">车次编号</label>
            <input v-model="form.name" placeholder="例如：G101">
          </div>
          <div class="form-group">
            <label class="form-label">列车类型</label>
            <select v-model="form.trainType">
              <option value="CRH2">CRH2 (1220座)</option>
              <option value="CRH5">CRH5 (1244座)</option>
            </select>
          </div>
        </div>
        <div class="form-row">
          <div class="form-group">
            <label class="form-label">出发站ID</label>
            <input v-model.number="form.fromStationId" type="number">
          </div>
          <div class="form-group">
            <label class="form-label">到达站ID</label>
            <input v-model.number="form.toStationId" type="number">
          </div>
        </div>
        <div class="form-row">
          <div class="form-group">
            <label class="form-label">出发城市ID</label>
            <input v-model.number="form.fromCityId" type="number">
          </div>
          <div class="form-group">
            <label class="form-label">到达城市ID</label>
            <input v-model.number="form.toCityId" type="number">
          </div>
        </div>
        <div class="form-group">
          <label class="form-label">座位数量</label>
          <input v-model.number="form.seatNum" type="number">
        </div>
      </div>
      <div class="modal-footer">
        <button class="btn btn-secondary btn-sm" @click="showModal=false">取消</button>
        <button class="btn btn-primary btn-sm" @click="save">{{ editing ? '更新' : '创建' }}</button>
      </div>
    </div>
  </div>
</div>

<script>
  var app;
  document.addEventListener('DOMContentLoaded', function(){
    app = Vue.createApp({
      data: function(){ return {
        list: [], searchText: '', showModal: false, editing: false,
        pageNo: 1, pageSize: 15,
        form: { id: null, name: '', trainType: 'CRH2', fromStationId: null, toStationId: null, fromCityId: null, toCityId: null, seatNum: 0 }
      }},
      computed: {
        filteredList: function(){
          var s = this.searchText.toLowerCase();
          if (!s) return this.list;
          return this.list.filter(function(i){ return i.name.toLowerCase().indexOf(s) !== -1 || (i.fromStation && i.fromStation.toLowerCase().indexOf(s) !== -1); });
        },
        total: function() { return this.filteredList.length; },
        totalPages: function() { return Math.max(1, Math.ceil(this.total / this.pageSize)); },
        pagedList: function() {
          var start = (this.pageNo - 1) * this.pageSize;
          return this.filteredList.slice(start, start + this.pageSize);
        },
        visiblePages: function() {
          var tp = this.totalPages, pn = this.pageNo;
          var s = Math.max(1, pn - 2), e = Math.min(tp, pn + 2);
          var arr = []; for (var i = s; i <= e; i++) arr.push(i); return arr;
        }
      },
      methods: {
        fetch: function(){
          var self = this;
          fetch('/admin/train/number/list.json').then(function(r){ return r.json(); }).then(function(d){
            if (d.ret) self.list = d.data || [];
          });
        },
        goPage: function(n) { if (n >= 1 && n <= this.totalPages) this.pageNo = n; },
        openAdd: function(){ this.editing = false; this.form = { id: null, name: '', trainType: 'CRH2', fromStationId: null, toStationId: null, fromCityId: null, toCityId: null, seatNum: 0 }; this.showModal = true; },
        openEdit: function(item){ this.editing = true; this.form = { id: item.id, name: item.name, trainType: item.trainType || 'CRH2', fromStationId: item.fromStationId, toStationId: item.toStationId, fromCityId: item.fromCityId, toCityId: item.toCityId, seatNum: item.seatNum }; this.showModal = true; },
        save: function(){
          var self = this;
          var url = this.editing ? '/admin/train/number/update.json' : '/admin/train/number/save.json';
          var body = new URLSearchParams();
          for (var k in this.form) { if (this.form[k] != null) body.append(k, this.form[k]); }
          fetch(url, { method: 'POST', headers: { 'Content-Type': 'application/x-www-form-urlencoded' }, body: body })
            .then(function(r){ return r.json(); }).then(function(d){
              if (d.ret) { self.showModal = false; self.fetch(); }
            });
        },
        confirmDelete: function(item){
          if (confirm('确定删除车次 ' + item.name + '？')) {
            fetch('/admin/train/number/delete.json?id=' + item.id).then(function(r){ return r.json(); }).then(function(d){
              if (d.ret) { app.fetch(); }
            });
          }
        }
      },
      mounted: function(){ this.fetch(); }
    }).mount('#app');
  });
</script>
