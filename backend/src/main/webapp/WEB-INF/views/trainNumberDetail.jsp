<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ include file="common/backend_common.jsp" %>
<style>
  .search-bar { display: flex; gap: 10px; align-items: center; margin-bottom: 16px; }
  .search-bar input, .search-bar select { width: 160px; }
  .table-actions { display: flex; gap: 6px; }
  /* virtual scroll */
  .v-scroll-wrap {
    height: calc(100vh - 220px);
    overflow-y: auto;
    position: relative;
  }
  .v-scroll-wrap table { table-layout: fixed; }
  .v-scroll-wrap thead {
    position: sticky; top: 0; z-index: 2;
  }
</style>

<div id="app" v-cloak>
  <div class="panel">
    <div class="panel-header">
      <div class="panel-title">车次详情管理</div>
      <div class="panel-header-actions">
        <div class="search-bar" style="margin:0">
          <select v-model="trainFilter" @change="resetScroll">
            <option value="">全部车次</option>
            <option v-for="n in trainNumbers" :value="n">{{ n }}</option>
          </select>
          <input v-model="searchText" @input="resetScroll" placeholder="搜索车站...">
        </div>
        <button class="btn btn-primary btn-sm" @click="openAdd">+ 新增停靠站</button>
      </div>
    </div>
    <div class="panel-body v-scroll-wrap" @scroll="onScroll" ref="scrollContainer" style="padding:0">
      <table>
        <thead>
          <tr><th style="width:60px">ID</th><th style="width:80px">车次</th><th style="width:50px">站序</th><th>出发站</th><th>到达站</th><th style="width:80px">行程(分)</th><th style="width:80px">等待(分)</th><th style="width:80px">票价</th><th style="width:80px">操作</th></tr>
        </thead>
        <tbody>
          <tr v-if="topSpacerHeight > 0" :style="{ height: topSpacerHeight + 'px' }" aria-hidden="true"></tr>
          <tr v-for="item in visibleData" :key="item.id">
            <td style="color:var(--text-dim);font-family:var(--font-mono);font-size:12px">{{ item.id }}</td>
            <td style="font-weight:600;color:var(--text)">{{ item.trainNumber }}</td>
            <td><span class="badge badge-info">{{ item.stationIndex }}</span></td>
            <td>{{ item.fromStation }}</td>
            <td>{{ item.toStation }}</td>
            <td style="font-family:var(--font-mono);color:var(--text-dim)">{{ item.relativeMinute }} min</td>
            <td style="font-family:var(--font-mono);color:var(--text-dim)">{{ item.waitMinute }} min</td>
            <td style="font-family:var(--font-mono)">{{ item.money }}</td>
            <td>
              <button class="btn btn-ghost btn-xs" style="color:var(--cr)" @click="confirmDelete(item)">删除</button>
            </td>
          </tr>
          <tr v-if="bottomSpacerHeight > 0" :style="{ height: bottomSpacerHeight + 'px' }" aria-hidden="true"></tr>
          <tr v-if="filteredList.length === 0">
            <td colspan="9"><div class="empty-state"><div class="title">未找到车次详情</div><div class="desc">点击"+ 新增停靠站"为车次添加经停站</div></div></td>
          </tr>
        </tbody>
      </table>
    </div>
  </div>

  <div class="modal-overlay" v-if="showModal" @click.self="showModal=false">
    <div class="modal">
      <div class="modal-header">
        <div class="modal-title">新增停靠站</div>
        <span class="modal-close" @click="showModal=false">&times;</span>
      </div>
      <div class="modal-body">
        <div class="form-group">
          <label class="form-label">车次ID</label>
          <input v-model.number="form.trainNumberId" type="number" placeholder="车次ID">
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
            <label class="form-label">站序</label>
            <input v-model.number="form.stationIndex" type="number" placeholder="1, 2, ...">
          </div>
          <div class="form-group">
            <label class="form-label">行程时间(分)</label>
            <input v-model.number="form.relativeMinute" type="number">
          </div>
        </div>
        <div class="form-row">
          <div class="form-group">
            <label class="form-label">等待时间(分)</label>
            <input v-model.number="form.waitMinute" type="number">
          </div>
          <div class="form-group">
            <label class="form-label">票价</label>
            <input v-model="form.money" placeholder="例如：553.0 或 880/660/553">
          </div>
        </div>
      </div>
      <div class="modal-footer">
        <button class="btn btn-secondary btn-sm" @click="showModal=false">取消</button>
        <button class="btn btn-primary btn-sm" @click="save">创建</button>
      </div>
    </div>
  </div>
</div>

<script>
  var app;
  document.addEventListener('DOMContentLoaded', function(){
    var ROW_HEIGHT = 38;       // td padding 10+10 + line-height ~17 + border 1
    var BUFFER_ROWS = 5;       // overscan rows above and below viewport

    app = Vue.createApp({
      data: function(){ return {
        list: [], trainNumbers: [], searchText: '', trainFilter: '', showModal: false,
        scrollTop: 0, containerHeight: 600, itemHeight: ROW_HEIGHT,
        form: { trainNumberId: null, fromStationId: null, toStationId: null, stationIndex: 1, relativeMinute: 0, waitMinute: 0, money: '', fromCityId: null, toCityId: null }
      }},
      computed: {
        filteredList: function(){
          var self = this;
          var list = this.list;
          if (this.trainFilter) list = list.filter(function(i){ return i.trainNumber === self.trainFilter; });
          var s = this.searchText.toLowerCase();
          if (s) list = list.filter(function(i){ return (i.fromStation||'').toLowerCase().indexOf(s) !== -1 || (i.toStation||'').toLowerCase().indexOf(s) !== -1; });
          return list;
        },
        total: function() { return this.filteredList.length; },
        visibleCount: function() { return Math.ceil((this.containerHeight || 600) / this.itemHeight); },
        startIndex: function() {
          return Math.max(0, Math.floor(this.scrollTop / this.itemHeight) - BUFFER_ROWS);
        },
        endIndex: function() {
          return Math.min(this.total, Math.floor(this.scrollTop / this.itemHeight) + this.visibleCount + BUFFER_ROWS);
        },
        visibleData: function() {
          return this.filteredList.slice(this.startIndex, this.endIndex);
        },
        topSpacerHeight: function() { return this.startIndex * this.itemHeight; },
        bottomSpacerHeight: function() { return Math.max(0, (this.total - this.endIndex) * this.itemHeight); }
      },
      methods: {
        fetch: function(){
          var self = this;
          fetch('/admin/train/number/numberDetail/list.json').then(function(r){ return r.json(); }).then(function(d){
            if (d.ret) {
              self.list = d.data || [];
              var set = {};
              self.list.forEach(function(i){ if (i.trainNumber) set[i.trainNumber] = true; });
              self.trainNumbers = Object.keys(set).sort();
              // measure real row height after data loaded
              self.$nextTick(function(){ self.measureRowHeight(); });
            }
          });
        },
        measureRowHeight: function(){
          var el = this.$refs.scrollContainer;
          if (!el) return;
          var row = el.querySelector('tbody tr:not([aria-hidden])');
          if (row) { var h = row.offsetHeight; if (h > 0) this.itemHeight = h; }
        },
        onScroll: function(e) {
          this._pendingScrollTop = e.target.scrollTop;
          if (this._scrollRaf) return;
          var self = this;
          this._scrollRaf = true;
          requestAnimationFrame(function(){
            self.scrollTop = self._pendingScrollTop;
            self._scrollRaf = false;
          });
        },
        resetScroll: function(){
          this.scrollTop = 0;
          var el = this.$refs.scrollContainer;
          if (el) el.scrollTop = 0;
        },
        openAdd: function(){ this.form = { trainNumberId: null, fromStationId: null, toStationId: null, stationIndex: 1, relativeMinute: 0, waitMinute: 0, money: '', fromCityId: null, toCityId: null }; this.showModal = true; },
        save: function(){
          var self = this;
          var body = new URLSearchParams();
          for (var k in this.form) { if (this.form[k] != null) body.append(k, this.form[k]); }
          fetch('/admin/train/number/numberDetail/save.json', { method: 'POST', headers: { 'Content-Type': 'application/x-www-form-urlencoded' }, body: body })
            .then(function(r){ return r.json(); }).then(function(d){
              if (d.ret) { self.showModal = false; self.fetch(); }
            });
        },
        confirmDelete: function(item){
          if (confirm('确定删除车次 ' + item.trainNumber + ' 的第 ' + item.stationIndex + ' 站？')) {
            fetch('/admin/train/number/numberDetail/delete.json?id=' + item.id).then(function(r){ return r.json(); }).then(function(d){
              if (d.ret) { app.fetch(); }
            });
          }
        }
      },
      mounted: function(){
        var self = this;
        this.fetch();
        this.$nextTick(function(){
          var el = self.$refs.scrollContainer;
          if (el) self.containerHeight = el.clientHeight;
          window.addEventListener('resize', function(){
            if (el) self.containerHeight = el.clientHeight;
          });
        });
      }
    }).mount('#app');
  });
</script>
