<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ include file="../common/frontend_common.jsp" %>

<div id="app" v-cloak>
  <!-- 顶栏（Topbar = 顶部导航栏） -->
  <header class="topbar">
    <a href="/" class="topbar-logo">
      <div class="logo-mark">铁</div>
      <div class="logo-text">NEXT 12306</div>
      <div class="logo-sub">CHINA RAILWAY</div>
    </a>
    <nav class="topbar-nav">
      <a href="/" class="active">首页</a>
      <a href="#" @click.prevent="goOrders" v-if="user">我的订单</a>
      <a href="#" @click.prevent="goTravellers" v-if="user">乘车人</a>
    </nav>
    <div class="topbar-user">
      <template v-if="user">
        <span v-if="user.verifyStatus !== 1" class="verify-badge unverified" @click="showVerifyModal = true" title="点击进行实名认证">⚠ 未实名</span>
        <span v-else class="verify-badge verified">✓ 已实名</span>
        <span class="greeting">你好，<span>{{ user.name }}</span></span>
        <button class="btn btn-sm btn-ghost" style="color:var(--cw);border-color:rgba(245,240,232,0.3)" @click="logout">退出</button>
      </template>
      <button v-else class="btn btn-sm" style="background:var(--cr);color:var(--white);border-color:var(--cr)" @click="showLoginModal = true">登录 / 注册</button>
    </div>
  </header>

  <!-- Hero 横幅（Hero = 首屏大标题区） -->
  <div class="hero" v-if="!showResults">
    <!-- 背景几何装饰：放射线 + 同心圆（呼应「全国高铁网」母题，纯装饰） -->
    <div class="hero-geo" aria-hidden="true">
      <svg viewBox="0 0 600 400" preserveAspectRatio="xMinYMid meet">
        <g stroke="#1A1A1A" stroke-width="1.5">
          <line x1="0" y1="0" x2="600" y2="120"/>
          <line x1="0" y1="0" x2="600" y2="240"/>
          <line x1="0" y1="0" x2="600" y2="360"/>
          <line x1="0" y1="0" x2="420" y2="400"/>
          <line x1="0" y1="0" x2="200" y2="400"/>
        </g>
        <g fill="#C41E3A">
          <circle cx="420" cy="168" r="4"/>
          <circle cx="560" cy="336" r="5"/>
          <circle cx="300" cy="288" r="3.5"/>
        </g>
      </svg>
    </div>
    <div class="hero-sun" aria-hidden="true"></div>

    <span class="hero-tagline">追 风 逐 电 · 中 国 速 度</span>
    <h1>中国<span class="accent">高铁</span>票务系统</h1>
    <p>覆盖全国 2000+ 车站，实时查询余票，即搜即得</p>

    <!-- 热门路线跑马灯（Marquee = 无缝横向滚动，纯装饰） -->
    <div class="hero-routes" aria-hidden="true">
      <div class="hero-routes-track">
        <span class="hero-route">北京 <span class="r-arrow">→</span> 上海</span><span class="hero-route"><span class="r-dot"></span> 北京 <span class="r-arrow">→</span> 广州</span><span class="hero-route"><span class="r-dot"></span> 成都 <span class="r-arrow">→</span> 重庆</span><span class="hero-route"><span class="r-dot"></span> 武汉 <span class="r-arrow">→</span> 长沙</span><span class="hero-route"><span class="r-dot"></span> 西安 <span class="r-arrow">→</span> 郑州</span><span class="hero-route"><span class="r-dot"></span> 杭州 <span class="r-arrow">→</span> 南京</span><span class="hero-route"><span class="r-dot"></span> 深圳 <span class="r-arrow">→</span> 广州</span><span class="hero-route"><span class="r-dot"></span> 沈阳 <span class="r-arrow">→</span> 大连</span>
        <span class="hero-route">北京 <span class="r-arrow">→</span> 上海</span><span class="hero-route"><span class="r-dot"></span> 北京 <span class="r-arrow">→</span> 广州</span><span class="hero-route"><span class="r-dot"></span> 成都 <span class="r-arrow">→</span> 重庆</span><span class="hero-route"><span class="r-dot"></span> 武汉 <span class="r-arrow">→</span> 长沙</span><span class="hero-route"><span class="r-dot"></span> 西安 <span class="r-arrow">→</span> 郑州</span><span class="hero-route"><span class="r-dot"></span> 杭州 <span class="r-arrow">→</span> 南京</span><span class="hero-route"><span class="r-dot"></span> 深圳 <span class="r-arrow">→</span> 广州</span><span class="hero-route"><span class="r-dot"></span> 沈阳 <span class="r-arrow">→</span> 大连</span>
      </div>
    </div>
  </div>

  <!-- 查询面板 -->
  <div class="main">
    <div class="panel">
      <div class="panel-header">
        <div class="panel-title">车次查询</div>
        <div class="panel-header-actions" v-if="showResults">
          <button class="btn btn-ghost btn-sm" @click="showResults = false">← 返回查询</button>
        </div>
      </div>
      <div class="panel-body">
        <div class="form-row">
          <div class="form-group">
            <label class="form-label">出发省</label>
            <select v-model="search.fromProvinceId" @change="onFromProvinceChange">
              <option value="">请选择省份</option>
              <option v-for="p in provinces" :key="p.id" :value="p.id">{{ p.name }}</option>
            </select>
          </div>
          <div class="form-group">
            <label class="form-label">出发站</label>
            <select v-model="search.fromStationId" @change="onFromStationChange">
              <option value="">请选择出发站</option>
              <option v-for="s in fromProvinceStations" :key="s.id" :value="s.id">{{ s.cityName }} — {{ s.name }}</option>
            </select>
          </div>
          <div class="form-group">
            <label class="form-label">到达省</label>
            <select v-model="search.toProvinceId" @change="onToProvinceChange">
              <option value="">请选择省份</option>
              <option v-for="p in provinces" :key="p.id" :value="p.id">{{ p.name }}</option>
            </select>
          </div>
          <div class="form-group">
            <label class="form-label">到达站</label>
            <select v-model="search.toStationId">
              <option value="">请选择到达站</option>
              <option v-for="s in toProvinceStations" :key="s.id" :value="s.id">{{ s.cityName }} — {{ s.name }}</option>
            </select>
          </div>
          <div class="form-group">
            <label class="form-label">出发日期</label>
            <input type="date" v-model="search.date" :min="today">
          </div>
          <div class="form-group" style="display:flex;align-items:flex-end">
            <button class="btn btn-primary btn-lg" @click="doSearch" :disabled="!canSearch">
              查询
            </button>
          </div>
        </div>
      </div>
    </div>

    <!-- 查询结果面板 -->
    <div class="panel" v-if="showResults">
      <div class="panel-header">
        <div class="panel-title">查询结果</div>
        <span style="color:rgba(245,240,232,0.6);font-size:12px">
          {{ fromName }} → {{ toName }} &nbsp; {{ search.date }} &nbsp; 共 {{ resultList.length }} 趟
        </span>
      </div>
      <div class="panel-body" style="padding:0">
        <table>
          <thead>
            <tr>
              <th>车次</th>
              <th>出发站</th>
              <th>到达站</th>
              <th>车型</th>
              <th>余票</th>
              <th style="width:100px">操作</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="item in resultList" :key="item.id">
              <td style="font-weight:700">{{ item.number }}</td>
              <td>{{ fromName }}</td>
              <td>{{ toName }}</td>
              <td><span class="type-badge">{{ item.trainType }}</span></td>
              <td>
                <span class="left-count" :class="{ few: item.leftCount < 20 }">{{ item.leftCount }}</span>
                <span style="font-size:11px;color:var(--text-dim)"> 张</span>
              </td>
              <td>
                <button class="btn btn-primary btn-sm" :disabled="item.leftCount <= 0" @click="goBook(item)">
                  {{ item.leftCount > 0 ? '预订' : '售罄' }}
                </button>
              </td>
            </tr>
            <tr v-if="resultList.length === 0">
              <td colspan="6">
                <div class="empty-state">
                  <div class="title">未找到符合条件的车次</div>
                  <div class="desc">请更换出发站/到达站或日期后重新查询</div>
                </div>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </div>

    <!-- 我的订单面板 -->
    <div class="panel" v-if="showOrders">
      <div class="panel-header">
        <div class="panel-title">我的订单</div>
        <div class="panel-header-actions">
          <a class="btn btn-sm" style="background:var(--cr);color:var(--white);border-color:var(--cr);text-decoration:none" href="/user/exportOrders.csv">导出CSV</a>
          <button class="btn btn-ghost btn-sm" @click="showOrders = false">关闭</button>
        </div>
      </div>
      <div class="panel-body" style="padding:0">
        <table>
          <thead>
            <tr><th>订单编号</th><th>车次</th><th>日期</th><th>座位信息</th><th>金额</th><th>状态</th></tr>
          </thead>
          <tbody>
            <tr v-for="o in orderList" :key="o.trainOrder.orderId">
              <td style="font-family:var(--font-mono);font-size:11px">{{ o.trainOrder.orderId }}</td>
              <td>{{ o.trainOrder.trainNumberId }}</td>
              <td>{{ o.seatInfo }}</td>
              <td>{{ o.fromStationName }} → {{ o.toStationName }}</td>
              <td style="font-weight:700">{{ o.trainOrder.totalMoney }} 元</td>
              <td>
                <span class="badge" :class="statusBadge(o.trainOrder.status)">{{ statusText(o.trainOrder.status) }}</span>
              </td>
            </tr>
            <tr v-if="orderList.length === 0">
              <td colspan="6">
                <div class="empty-state"><div class="title">暂无订单</div></div>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </div>
  </div>

    <!-- 乘车人管理面板 -->
    <div class="panel" v-if="showTravellers">
      <div class="panel-header">
        <div class="panel-title">乘车人管理</div>
        <div class="panel-header-actions">
          <span style="font-size:11px;color:rgba(245,240,232,0.6)">共 {{ travellerList.length }} 人</span>
          <button class="btn btn-sm" style="background:var(--cr);color:var(--white);border-color:var(--cr)" @click="showAddTraveller = true">+ 添加</button>
          <button class="btn btn-ghost btn-sm" @click="showTravellers = false">关闭</button>
        </div>
      </div>
      <div class="panel-body" style="padding:0">
        <table>
          <thead>
            <tr><th>姓名</th><th>身份证号</th><th>类型</th></tr>
          </thead>
          <tbody>
            <tr v-for="t in travellerList" :key="t.id">
              <td style="font-weight:700">{{ t.name }}</td>
              <td>{{ t.idNumber }}</td>
              <td><span class="type-badge">{{ t.adultFlag === 1 ? '成人' : '儿童' }}</span></td>
            </tr>
            <tr v-if="travellerList.length === 0">
              <td colspan="3">
                <div class="empty-state"><div class="title">暂无乘车人</div><div class="desc">点击"添加"按钮添加乘车人</div></div>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </div>

  <!-- 底部 -->
  <footer class="footer-bar">
    NEXT 12306 — 中国高铁票务系统 &copy; 2026
  </footer>

  <!-- 登录 / 注册弹窗（Modal = 模态弹窗） -->
  <div class="modal-overlay" v-if="showLoginModal" @click.self="showLoginModal = false">
    <div class="modal-box">
      <div class="modal-header">
        <div class="modal-title">{{ isRegMode ? '注册' : '登录' }}</div>
        <button class="modal-close" @click="showLoginModal = false">&times;</button>
      </div>
      <div class="modal-body">
        <!-- 登录方式切换（Toggle = 切换开关） -->
        <div class="toggle-row">
          <button class="toggle-btn" :class="{ active: loginType === 'phone' }" @click="loginType = 'phone'">手机号</button>
          <button class="toggle-btn" :class="{ active: loginType === 'studentId' }" @click="loginType = 'studentId'">学号</button>
        </div>
        <!-- 账号输入框 -->
        <div class="form-group">
          <label class="form-label">{{ loginType === 'phone' ? '手机号' : '学号' }}</label>
          <input v-model="loginAccount" :placeholder="loginType === 'phone' ? '请输入手机号' : '请输入学号'">
        </div>
        <!-- 昵称（仅注册时显示） -->
        <div class="form-group" v-if="isRegMode">
          <label class="form-label">昵称</label>
          <input v-model="loginName" placeholder="请输入昵称">
        </div>
        <!-- 密码 -->
        <div class="form-group">
          <label class="form-label">密码</label>
          <input v-model="loginPassword" type="password" placeholder="请输入密码">
        </div>
        <!-- 错误提示 -->
        <div class="modal-error" v-if="loginError">{{ loginError }}</div>
        <!-- 按钮 -->
        <button class="btn btn-primary" style="width:100%;justify-content:center;padding:12px" @click="doLogin" :disabled="!canSubmit">
          {{ isRegMode ? '注册' : '登录' }}
        </button>
        <!-- 切换登录 / 注册 -->
        <div style="text-align:center;margin-top:12px">
          <button class="btn-link" @click="isRegMode = !isRegMode; loginError = ''">
            {{ isRegMode ? '已有账号？去登录' : '没有账号？去注册' }}
          </button>
        </div>
      </div>
    </div>
  </div>

  <!-- 预订确认弹窗 -->
  <div class="modal-overlay" v-if="showBookModal" @click.self="showBookModal = false">
    <div class="modal-box">
      <div class="modal-header">
        <div class="modal-title">确认预订</div>
        <button class="modal-close" @click="showBookModal = false">&times;</button>
      </div>
      <div class="modal-body">
        <div style="margin-bottom:16px;padding:12px;background:var(--cw);border:2px solid var(--border-solid)">
          <div style="font-weight:800;font-size:14px;margin-bottom:4px">{{ bookTrain.number }}</div>
          <div style="font-size:12px;color:var(--text-dim)">{{ fromName }} → {{ toName }}</div>
          <div style="font-size:12px;color:var(--text-dim)">{{ search.date }} · 余票 {{ bookTrain.leftCount }} 张</div>
        </div>
        <div class="form-group">
          <label class="form-label">选择乘车人</label>
          <div v-if="travellerList.length === 0" style="font-size:12px;color:var(--co)">
            暂无乘车人，请先在「乘车人」页面添加
          </div>
          <label v-for="t in travellerList" :key="t.id" style="display:flex;align-items:center;gap:8px;padding:8px;cursor:pointer;border:2px solid var(--border-solid);margin-bottom:4px">
            <input type="checkbox" :value="t.id" v-model="selectedTravellerIds" style="width:auto">
            <span style="font-weight:700">{{ t.name }}</span>
            <span style="font-size:12px;color:var(--text-dim)">{{ t.idNumber }}</span>
          </label>
        </div>
        <div class="modal-error" v-if="bookError">{{ bookError }}</div>
        <button class="btn btn-primary" style="width:100%;justify-content:center;padding:12px"
                @click="doBook" :disabled="selectedTravellerIds.length === 0 || bookLoading">
          {{ bookLoading ? '下单中...' : '确认下单' }}
        </button>
      </div>
    </div>
  </div>

  <!-- 添加乘车人弹窗 -->
  <div class="modal-overlay" v-if="showAddTraveller" @click.self="showAddTraveller = false">
    <div class="modal-box">
      <div class="modal-header">
        <div class="modal-title">添加乘车人</div>
        <button class="modal-close" @click="showAddTraveller = false">&times;</button>
      </div>
      <div class="modal-body">
        <div class="form-group">
          <label class="form-label">姓名</label>
          <input v-model="newTravellerName" placeholder="请输入乘车人姓名" maxlength="20">
        </div>
        <div class="form-group">
          <label class="form-label">身份证号</label>
          <input v-model="newTravellerIdNumber" placeholder="请输入18位身份证号" maxlength="18">
        </div>
        <div class="form-group">
          <label class="form-label">类型</label>
          <select v-model="newTravellerType">
            <option value="1">成人</option>
            <option value="0">儿童</option>
          </select>
        </div>
        <div class="modal-error" v-if="addTravellerError">{{ addTravellerError }}</div>
        <button class="btn btn-primary" style="width:100%;justify-content:center;padding:12px"
                @click="doAddTraveller" :disabled="!newTravellerName || !newTravellerIdNumber || addTravellerLoading">
          {{ addTravellerLoading ? '添加中...' : '添加' }}
        </button>
      </div>
    </div>
  </div>

  <!-- 实名认证弹窗（登录后才可操作） -->
  <div class="modal-overlay" v-if="showVerifyModal" @click.self="showVerifyModal = false">
    <div class="modal-box">
      <div class="modal-header">
        <div class="modal-title">实名认证</div>
        <button class="modal-close" @click="showVerifyModal = false">&times;</button>
      </div>
      <div class="modal-body">
        <div style="color:rgba(245,240,232,0.6);font-size:12px;margin-bottom:16px">
          根据铁路部门规定，购票前需完成实名认证。请填写身份证上的真实信息。
        </div>
        <div class="form-group">
          <label class="form-label">真实姓名</label>
          <input v-model="verifyRealName" placeholder="请输入身份证上的真实姓名" maxlength="20">
        </div>
        <div class="form-group">
          <label class="form-label">身份证号</label>
          <input v-model="verifyIdNumber" placeholder="请输入18位身份证号" maxlength="18">
        </div>
        <div class="modal-error" v-if="verifyError">{{ verifyError }}</div>
        <button class="btn btn-primary" style="width:100%;justify-content:center;padding:12px"
                @click="doVerify" :disabled="!verifyRealName || !verifyIdNumber || verifyLoading">
          {{ verifyLoading ? '提交中...' : '提交认证' }}
        </button>
      </div>
    </div>
  </div>

  <!-- AI 聊天悬浮按钮 -->
  <button class="chat-fab" @click="toggleChat" title="AI 智能助手">
    <span class="fab-tip">AI 智能助手</span>
    <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
      <rect x="3" y="7" width="18" height="13" rx="3"/>
      <path d="M8 7V5a4 4 0 018 0v2"/>
      <circle cx="9" cy="13" r="0.6" fill="currentColor"/>
      <circle cx="15" cy="13" r="0.6" fill="currentColor"/>
      <path d="M9.5 16c.7.7 1.6 1 2.5 1s1.8-.3 2.5-1"/>
    </svg>
  </button>

  <!-- AI 聊天面板 -->
  <div class="chat-panel" v-if="showChat">
    <div class="chat-panel-header">
      <span class="chat-panel-title">AI 智能助手</span>
      <button class="btn btn-sm btn-ghost" style="color:var(--cw);border-color:rgba(245,240,232,0.3)" @click="clearChat">新对话</button>
      <button class="btn btn-sm btn-ghost" style="color:var(--cw)" @click="showChat = false">&times;</button>
    </div>
    <div class="chat-messages" ref="chatMessages">
      <div v-if="chatMessages.length === 0" style="text-align:center;color:var(--text-dim);padding:24px;font-size:12px">
        我是 12306 智能助手<br>帮你查车次、查余票、下单<br>也能问我退改签、学生票等规则<br>直接跟我说就好
      </div>
      <div v-for="(msg, idx) in chatMessages" :key="idx" class="chat-msg" :class="msg.role">
        {{ msg.text }}
      </div>
    </div>
    <div class="chat-input-row">
      <input v-model="chatInput" @keyup.enter="sendChat" placeholder="输入你的需求..." :disabled="chatLoading">
      <button class="btn btn-primary btn-sm" @click="sendChat" :disabled="chatLoading || !chatInput.trim()">
        发送
      </button>
    </div>
  </div>
</div>

<script>
  var app;
  document.addEventListener('DOMContentLoaded', function(){
    app = Vue.createApp({
      data: function(){ return {
        user: null,
        csrfToken: null,
        provinceTree: [],
        search: { fromProvinceId: '', fromStationId: '', toProvinceId: '', toStationId: '', date: '' },
        showResults: false,
        showOrders: false,
        resultList: [],
        orderList: [],
        loading: false,
        today: new Date().toISOString().slice(0, 10),
        // 登录 / 注册相关
        showLoginModal: false,
        isRegMode: false,
        loginType: 'phone',
        loginAccount: '',
        loginPassword: '',
        loginName: '',
        loginError: '',
        // 预订相关
        showBookModal: false,
        bookTrain: {},
        selectedTravellerIds: [],
        bookError: '',
        bookLoading: false,
        // 乘车人管理
        showTravellers: false,
        showAddTraveller: false,
        travellerList: [],
        newTravellerName: '',
        newTravellerIdNumber: '',
        newTravellerType: '1',
        addTravellerError: '',
        addTravellerLoading: false,
        // 实名认证相关
        showVerifyModal: false,
        verifyRealName: '',
        verifyIdNumber: '',
        verifyError: '',
        verifyLoading: false,
        // AI 聊天相关
        showChat: false,
        chatInput: '',
        chatMessages: [],
        chatLoading: false,
        chatSessionId: null
      }},
      computed: {
        provinces: function(){
          return this.provinceTree.map(function(p){ return { id: p.id, name: p.name }; });
        },
        fromProvinceStations: function(){
          var self = this;
          var p = this.provinceTree.find(function(p){ return p.id == self.search.fromProvinceId; });
          return p ? p.stations : [];
        },
        toProvinceStations: function(){
          var self = this;
          var p = this.provinceTree.find(function(p){ return p.id == self.search.toProvinceId; });
          return p ? p.stations : [];
        },
        canSearch: function(){
          return this.search.fromStationId && this.search.toStationId && this.search.date;
        },
        fromName: function(){
          var s = this.findStationById(this.search.fromStationId);
          return s ? s.name : '';
        },
        toName: function(){
          var s = this.findStationById(this.search.toStationId);
          return s ? s.name : '';
        },
        canSubmit: function(){
          if (!this.loginAccount || !this.loginPassword) return false;
          if (this.isRegMode && !this.loginName) return false;
          return true;
        }
      },
      methods: {
        fetchUser: function(){
          var self = this;
          fetch('/info.json').then(function(r){ return r.json(); }).then(function(d){
            if (d.ret && d.data) {
              if (d.data.user) {
                self.user = d.data.user;
                self.csrfToken = d.data.csrfToken || null;
              } else {
                self.user = d.data;
              }
              self.fetchVerifyStatus();
            }
          });
        },
        fetchStations: function(){
          var self = this;
          fetch('/stationTree.json').then(function(r){ return r.json(); }).then(function(d){
            if (d.ret) self.provinceTree = d.data || [];
          });
        },
        findStationById: function(id){
          for (var i = 0; i < this.provinceTree.length; i++) {
            var stations = this.provinceTree[i].stations;
            for (var j = 0; j < stations.length; j++) {
              if (stations[j].id == id) return stations[j];
            }
          }
          return null;
        },
        onFromProvinceChange: function(){
          this.search.fromStationId = '';
        },
        onToProvinceChange: function(){
          this.search.toStationId = '';
        },
        // ── 登录 / 注册 ──
        doLogin: function(){
          if (!this.canSubmit) return;
          var self = this;
          this.loginError = '';
          var url = this.isRegMode ? '/register.json' : '/login.json';
          var body = 'loginType=' + encodeURIComponent(this.loginType)
              + '&account=' + encodeURIComponent(this.loginAccount)
              + '&password=' + encodeURIComponent(this.loginPassword);
          if (this.isRegMode) {
              body += '&name=' + encodeURIComponent(this.loginName);
          }
          fetch(url, {
            method: 'POST',
            headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
            body: body
          }).then(function(r){ return r.json(); }).then(function(d){
            if (d.ret) {
              self.user = d.data;
              self.showLoginModal = false;
              self.resetLoginForm();
              self.fetchUser();
              // 登录成功后拉认证状态
              self.fetchVerifyStatus();
            } else {
              self.loginError = d.msg || '操作失败';
            }
          }).catch(function(){
            self.loginError = '网络异常，请稍后重试';
          });
        },
        resetLoginForm: function(){
          this.loginAccount = '';
          this.loginPassword = '';
          this.loginName = '';
          this.loginError = '';
          this.isRegMode = false;
        },
        // ── 乘车人管理 ──
        goTravellers: function(){
          this.showResults = false;
          this.showOrders = false;
          this.showTravellers = !this.showTravellers;
          if (this.showTravellers) this.fetchTravellers();
        },
        fetchTravellers: function(){
          var self = this;
          fetch('/user/travellerList.json').then(function(r){ return r.json(); }).then(function(d){
            if (d.ret) self.travellerList = d.data || [];
          });
        },
        doAddTraveller: function(){
          var self = this;
          this.addTravellerError = '';
          this.addTravellerLoading = true;
          var body = 'name=' + encodeURIComponent(this.newTravellerName)
              + '&idNumber=' + encodeURIComponent(this.newTravellerIdNumber)
              + '&adultFlag=' + this.newTravellerType;
          fetch('/user/addTraveller.json', {
            method: 'POST',
            headers: { 'Content-Type': 'application/x-www-form-urlencoded', 'X-CSRF-TOKEN': self.csrfToken || '' },
            body: body
          }).then(function(r){ return r.json(); }).then(function(d){
            self.addTravellerLoading = false;
            if (d.ret) {
              self.showAddTraveller = false;
              self.newTravellerName = '';
              self.newTravellerIdNumber = '';
              self.newTravellerType = '1';
              self.fetchTravellers();
            } else {
              self.addTravellerError = d.msg || '添加失败';
            }
          }).catch(function(){
            self.addTravellerLoading = false;
            self.addTravellerError = '网络异常，请稍后重试';
          });
        },

        // ── 实名认证 ──
        fetchVerifyStatus: function(){
          var self = this;
          fetch('/verifyStatus.json').then(function(r){ return r.json(); }).then(function(d){
            if (d.ret && d.data) {
              // 将认证状态合并到 user 对象，顶栏直接读 user.verifyStatus
              self.user.realName = d.data.realName;
              self.user.idNumber = d.data.idNumber;
              self.user.verifyStatus = d.data.verifyStatus;
            }
          });
        },
        doVerify: function(){
          var self = this;
          this.verifyError = '';
          this.verifyLoading = true;
          var body = 'realName=' + encodeURIComponent(this.verifyRealName)
              + '&idNumber=' + encodeURIComponent(this.verifyIdNumber);
          fetch('/verify.json', {
            method: 'POST',
            headers: { 'Content-Type': 'application/x-www-form-urlencoded', 'X-CSRF-TOKEN': self.csrfToken || '' },
            body: body
          }).then(function(r){ return r.json(); }).then(function(d){
            self.verifyLoading = false;
            if (d.ret) {
              // 认证成功，更新 user 对象
              self.user.realName = d.data.realName;
              self.user.idNumber = d.data.idNumber;
              self.user.verifyStatus = d.data.verifyStatus;
              self.showVerifyModal = false;
              self.verifyRealName = '';
              self.verifyIdNumber = '';
            } else {
              self.verifyError = d.msg || '认证失败';
            }
          }).catch(function(){
            self.verifyLoading = false;
            self.verifyError = '网络异常，请稍后重试';
          });
        },
        logout: function(){
          var self = this;
          fetch('/logout.json').then(function(r){ return r.json(); }).then(function(){
            self.user = null;
            self.csrfToken = null;
            self.showResults = false;
            self.showOrders = false;
          });
        },
        // ── 查询 / 订单 ──
        doSearch: function(){
          if (!this.canSearch) return;
          var self = this;
          this.loading = true;
          var params = 'fromStationId=' + this.search.fromStationId + '&toStationId=' + this.search.toStationId + '&date=' + this.search.date;
          fetch('/front/searchLeftCount.json?' + params).then(function(r){ return r.json(); }).then(function(d){
            self.loading = false;
            self.showResults = true;
            self.showOrders = false;
            if (d.ret) self.resultList = d.data || [];
          }).catch(function(){
            self.loading = false;
          });
        },
        goBook: function(item){
          if (!this.user) { alert('请先登录'); return; }
          if (this.user.verifyStatus !== 1) { alert('请先完成实名认证'); return; }
          this.bookTrain = item;
          this.selectedTravellerIds = [];
          this.bookError = '';
          this.showBookModal = true;
          if (this.travellerList.length === 0) this.fetchTravellers();
        },
        doBook: function(){
          if (this.selectedTravellerIds.length === 0) return;
          var self = this;
          this.bookError = '';
          this.bookLoading = true;
          var date8 = this.search.date.replace(/-/g, '');
          var body = 'fromStationId=' + this.search.fromStationId
              + '&toStationId=' + this.search.toStationId
              + '&date=' + date8
              + '&number=' + encodeURIComponent(this.bookTrain.number)
              + '&travellerIds=' + this.selectedTravellerIds.join(',');
          fetch('/front/grab.json', {
            method: 'POST',
            headers: { 'Content-Type': 'application/x-www-form-urlencoded', 'X-CSRF-TOKEN': self.csrfToken || '' },
            body: body
          }).then(function(r){ return r.json(); }).then(function(d){
            self.bookLoading = false;
            if (d.ret) {
              self.showBookModal = false;
              alert('下单成功！\n30分钟内完成支付，否则订单将自动取消。');
            } else {
              self.bookError = d.msg || '下单失败';
            }
          }).catch(function(){
            self.bookLoading = false;
            self.bookError = '网络异常，请稍后重试';
          });
        },
        goOrders: function(){
          var self = this;
          this.showResults = false;
          this.showOrders = true;
          fetch('/user/getOrderList.json').then(function(r){ return r.json(); }).then(function(d){
            if (d.ret) self.orderList = d.data || [];
          });
        },
        statusBadge: function(status){
          if (status === 10) return 'badge-warning';
          if (status === 20) return 'badge-success';
          return 'badge-info';
        },
        statusText: function(status){
          if (status === 10) return '待支付';
          if (status === 20) return '已支付';
          if (status === 30) return '已取消';
          if (status === 40) return '已退款';
          return '未知';
        },
        // ── AI 聊天方法 ──
        toggleChat: function(){
          this.showChat = !this.showChat;
          if (this.showChat) {
            var self = this;
            this.$nextTick(function(){ self.scrollChatToBottom(); });
          }
        },
        sendChat: function(){
          var self = this;
          var msg = this.chatInput.trim();
          if (!msg || this.chatLoading) return;
          this.chatMessages.push({ role: 'user', text: msg });
          this.chatInput = '';
          var aiIdx = this.chatMessages.length;
          this.chatMessages.push({ role: 'ai', text: '' });
          this.chatLoading = true;
          this.$nextTick(function(){ self.scrollChatToBottom(); });
          var body = JSON.stringify({ message: msg, sessionId: self.chatSessionId || undefined });
          fetch('/ai/chat', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json', 'X-CSRF-TOKEN': self.csrfToken || '' },
            body: body
          }).then(function(r){ return r.json(); }).then(function(d){
            self.chatLoading = false;
            if (d.ret && d.data) {
              self.chatMessages[aiIdx].text = d.data.reply || '';
              self.chatSessionId = d.data.sessionId || self.chatSessionId;
            } else {
              self.chatMessages[aiIdx].text = '（' + (d.msg || '服务异常') + '）';
            }
            self.$nextTick(function(){ self.scrollChatToBottom(); });
          }).catch(function(){
            self.chatMessages[aiIdx].text = '（网络异常，请重试）';
            self.chatLoading = false;
          });
        },
        clearChat: function(){
          var self = this;
          fetch('/ai/chat/clear', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json', 'X-CSRF-TOKEN': self.csrfToken || '' },
            body: JSON.stringify({ sessionId: self.chatSessionId || '' })
          }).then(function(r){ return r.json(); }).then(function(){
            self.chatMessages = [];
            self.chatSessionId = null;
          });
        },
        scrollChatToBottom: function(){
          var el = this.$refs.chatMessages;
          if (el) el.scrollTop = el.scrollHeight;
        }
      },
      mounted: function(){
        this.fetchUser();
        this.fetchStations();
      }
    }).mount('#app');
  });
</script>
