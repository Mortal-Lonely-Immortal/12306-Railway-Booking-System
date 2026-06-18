<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ include file="common/backend_common.jsp" %>
<style>
  .search-bar { display: flex; gap: 10px; align-items: center; margin-bottom: 16px; }
  .search-bar input { width: 240px; }
  .table-actions { display: flex; gap: 6px; }
</style>

<div id="app" v-cloak>
  <div class="panel">
    <div class="panel-header">
      <div class="panel-title">车站管理</div>
      <div class="panel-header-actions">
        <div class="search-bar" style="margin:0">
          <input v-model="searchText" @input="pageNo=1" placeholder="搜索车站...">
        </div>
        <button class="btn btn-primary btn-sm" @click="openAdd">+ 新增车站</button>
      </div>
    </div>
    <div class="panel-body" style="padding:0">
      <table>
        <thead><tr><th>ID</th><th>车站名称</th><th>所属城市ID</th><th style="width:120px">操作</th></tr></thead>
        <tbody>
          <tr v-for="item in pagedList" :key="item.id">
            <td style="color:var(--text-dim);font-family:var(--font-mono);font-size:12px">{{ item.id }}</td>
            <td style="font-weight:500">{{ item.name }}</td>
            <td style="color:var(--text-dim)">{{ item.cityId }}</td>
            <td>
              <div class="table-actions">
                <button class="btn btn-ghost btn-xs" @click="openEdit(item)">编辑</button>
                <button class="btn btn-ghost btn-xs" style="color:var(--cr)" @click="confirmDelete(item)">删除</button>
              </div>
            </td>
          </tr>
          <tr v-if="filteredList.length === 0">
            <td colspan="4"><div class="empty-state"><div class="title">未找到车站</div><div class="desc">点击"+ 新增车站"创建一个</div></div></td>
          </tr>
        </tbody>
      </table>
      <%@ include file="common/vue_pagination.jsp" %>
    </div>
  </div>

  <div class="modal-overlay" v-if="showModal" @click.self="showModal=false">
    <div class="modal">
      <div class="modal-header">
        <div class="modal-title">{{ editing ? '编辑车站' : '新增车站' }}</div>
        <span class="modal-close" @click="showModal=false">&times;</span>
      </div>
      <div class="modal-body">
        <div class="form-group">
          <label class="form-label">车站名称</label>
          <input v-model="form.name" placeholder="例如：北京南站">
        </div>
        <div class="form-group">
          <label class="form-label">所属城市ID</label>
          <input v-model.number="form.cityId" type="number" placeholder="城市ID">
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
        form: { id: null, name: '', cityId: null }
      }},
      computed: {
        filteredList: function(){
          var s = this.searchText.toLowerCase();
          if (!s) return this.list;
          return this.list.filter(function(i){ return i.name.toLowerCase().indexOf(s) !== -1; });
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
          fetch('/admin/train/station/list.json').then(function(r){ return r.json(); }).then(function(d){
            if (d.ret) self.list = d.data || [];
          });
        },
        goPage: function(n) { if (n >= 1 && n <= this.totalPages) this.pageNo = n; },
        openAdd: function(){ this.editing = false; this.form = { id: null, name: '', cityId: null }; this.showModal = true; },
        openEdit: function(item){ this.editing = true; this.form = { id: item.id, name: item.name, cityId: item.cityId }; this.showModal = true; },
        save: function(){
          var self = this;
          var url = this.editing ? '/admin/train/station/update.json' : '/admin/train/station/save.json';
          var body = new URLSearchParams();
          if (this.editing) body.append('id', this.form.id);
          body.append('name', this.form.name);
          body.append('cityId', this.form.cityId);
          fetch(url, { method: 'POST', headers: { 'Content-Type': 'application/x-www-form-urlencoded' }, body: body })
            .then(function(r){ return r.json(); }).then(function(d){
              if (d.ret) { self.showModal = false; self.fetch(); }
            });
        },
        confirmDelete: function(item){
          if (confirm('确定删除 "' + item.name + '"？')) {
            fetch('/admin/train/station/delete.json?id=' + item.id).then(function(r){ return r.json(); }).then(function(d){
              if (d.ret) { app.fetch(); }
            });
          }
        }
      },
      mounted: function(){ this.fetch(); }
    }).mount('#app');
  });
</script>
