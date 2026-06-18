<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ include file="common/backend_common.jsp" %>
<script src="/js/chart.umd.min.js"></script>
<script src="/js/echarts.min.js"></script>
<style>
  .dash-wrap { max-width: 1100px; margin: 0 auto; }

  .dash-hero {
    position: relative; padding: 48px 32px 40px; margin-bottom: 24px;
    background: var(--white); border: 3px solid var(--ck);
    overflow: hidden;
  }
  .dash-hero::after {
    content: '';
    position: absolute; right: -40px; top: -20px;
    width: 200px; height: 200px;
    border: 4px solid var(--cr);
    border-radius: 50%;
    opacity: 0.2;
  }
  .dash-hero h1 { font-size: 28px; font-weight: 900; letter-spacing: 0.04em; position: relative; z-index: 1; }
  .dash-hero p { font-size: 13px; color: var(--text-dim); margin-top: 6px; position: relative; z-index: 1; }
  .dash-hero .tagline {
    display: inline-block; margin-top: 12px;
    font-size: 10px; font-weight: 800; letter-spacing: 0.2em;
    border: 2px solid var(--cr); padding: 4px 12px;
    color: var(--cr);
  }

  .stat-grid { display: grid; grid-template-columns: repeat(4, 1fr); gap: 14px; margin-bottom: 24px; }
  .stat-card {
    background: var(--white); border: 3px solid var(--ck);
    padding: 20px; position: relative;
  }
  .stat-card:nth-child(1) { box-shadow: 4px 4px 0 0 var(--cr); }
  .stat-card:nth-child(2) { box-shadow: 4px 4px 0 0 var(--cb); }
  .stat-card:nth-child(3) { box-shadow: 4px 4px 0 0 var(--ck); }
  .stat-card:nth-child(4) { box-shadow: 4px 4px 0 0 var(--co); }
  .stat-card .stat-label {
    font-size: 10px; font-weight: 800; color: var(--text-dim);
    letter-spacing: 0.12em; margin-bottom: 10px;
  }
  .stat-card .stat-label::before { content: '\25A0 '; color: var(--cr); font-size: 7px; }
  .stat-card .stat-value {
    font-size: 32px; font-weight: 900; color: var(--ck);
    font-family: var(--font-mono); letter-spacing: -0.02em;
  }
  .stat-card .stat-foot {
    margin-top: 8px; font-size: 10px; font-weight: 700;
    display: flex; align-items: center; gap: 4px;
  }
  .stat-up { color: var(--cr); }
  .stat-ok { color: var(--cb); }
  .stat-warn { color: var(--co); }

  .chart-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 14px; margin-bottom: 24px; }
  .chart-full { margin-bottom: 24px; }

  .chart-panel {
    background: var(--white); border: 3px solid var(--ck);
    box-shadow: 5px 5px 0 0 rgba(26,26,26,0.08);
  }
  .chart-panel-header {
    padding: 12px 18px; border-bottom: 2px solid var(--ck);
    background: var(--ck); color: var(--cw);
    font-size: 12px; font-weight: 800; letter-spacing: 0.06em;
    display: flex; align-items: center; gap: 8px;
  }
  .chart-panel-header::before { content: '\25A0 '; color: var(--cr); }
  .chart-panel-body { padding: 16px; position: relative; height: 320px; }
  .chart-panel-body canvas { max-height: 260px; }

  .map-panel-body { padding: 0; position: relative; height: 500px; }

  .refresh-bar {
    display: flex; align-items: center; justify-content: space-between;
    margin-bottom: 16px; font-size: 11px; color: var(--text-dim);
  }
  .refresh-dot { width: 6px; height: 6px; background: var(--cr); animation: pulse 2s infinite; }
  @keyframes pulse { 0%, 100% { opacity: 1; } 50% { opacity: 0.3; } }

  .congestion-legend {
    display: flex; gap: 24px; align-items: center; margin-left: auto;
    font-size: 10px; font-weight: 700;
  }
  .congestion-legend span { display: flex; align-items: center; gap: 4px; }
  .congestion-legend .dot { width: 10px; height: 10px; border: 2px solid var(--ck); }

  [v-cloak] { display: none; }
</style>

<div id="app" class="dash-wrap" v-cloak>
  <div class="dash-hero">
    <h1>NEXT 12306 管理后台</h1>
    <p>城市 · 车站 · 车次 · 座位 · 乘客 — 全链路高铁票务调度中枢</p>
    <span class="tagline">追 风 逐 电</span>
  </div>

  <!-- 统计卡片 -->
  <div class="refresh-bar">
    <span><span class="refresh-dot"></span> 实时监控中 · 每 30s 刷新</span>
    <span>数据日期：{{ today }}</span>
  </div>

  <div class="stat-grid">
    <div class="stat-card">
      <div class="stat-label">运营车次</div>
      <div class="stat-value">{{ overview.totalTrains }}</div>
      <div class="stat-foot stat-up">运行中</div>
    </div>
    <div class="stat-card">
      <div class="stat-label">注册旅客</div>
      <div class="stat-value">{{ overview.totalUsers }}</div>
      <div class="stat-foot stat-ok">活跃用户</div>
    </div>
    <div class="stat-card">
      <div class="stat-label">今日出票</div>
      <div class="stat-value">{{ overview.todayOrders }}</div>
      <div class="stat-foot stat-warn">实时订单</div>
    </div>
    <div class="stat-card">
      <div class="stat-label">今日营收</div>
      <div class="stat-value">{{ fmtMoney(overview.todayRevenue) }}</div>
      <div class="stat-foot stat-ok">已支付金额</div>
    </div>
  </div>

  <!-- 中国地图：省份车站爆满情况 -->
  <div class="chart-full chart-panel">
    <div class="chart-panel-header">
      全国车站拥堵热力图 · 每 1 小时刷新
      <div class="congestion-legend">
        <span><span class="dot" style="background:#22863a"></span> 正常</span>
        <span><span class="dot" style="background:#b08800"></span> 繁忙</span>
        <span><span class="dot" style="background:#cb2431"></span> 爆满</span>
      </div>
    </div>
    <div class="map-panel-body" id="chinaMap"></div>
  </div>

  <!-- 全宽：按小时柱状图 -->
  <div class="chart-full chart-panel">
    <div class="chart-panel-header">小时订单分布（柱状图）</div>
    <div class="chart-panel-body"><canvas id="chartHourly"></canvas></div>
  </div>

  <!-- 2 列：饼图 + 车站 TOP10 -->
  <div class="chart-grid">
    <div class="chart-panel">
      <div class="chart-panel-header">订单状态占比（饼图）</div>
      <div class="chart-panel-body"><canvas id="chartStatus"></canvas></div>
    </div>
    <div class="chart-panel">
      <div class="chart-panel-header">出发站 TOP10（柱状图）</div>
      <div class="chart-panel-body"><canvas id="chartStation"></canvas></div>
    </div>
  </div>
</div>

<script>
  const { createApp, ref, onMounted, onUnmounted } = Vue;

  createApp({
    setup() {
      const today = ref(new Date().toISOString().slice(0, 10));
      const overview = ref({ totalTrains: '--', totalUsers: '--', todayOrders: '--', todayRevenue: 0 });

      let chartHourly = null, chartStatus = null, chartStation = null;
      let chinaMapChart = null;
      let timer30s = null, timerHourly = null;
      let chinaGeoLoaded = false;

      const API = '/admin/analytics';

      const CHART_COLORS = ['#C41E3A', '#2B5F8A', '#E8833A', '#1A1A1A', '#F0D78C',
        '#6B6560', '#8B4513', '#2E8B57', '#4169E1', '#DC143C'];

      const CONGEST_COLORS = { 0: '#22863a', 1: '#b08800', 2: '#cb2431' };
      const CONGEST_LABELS = { 0: '正常', 1: '繁忙', 2: '爆满' };

      function fmtMoney(n) {
        if (n === 0) return '¥0';
        if (!n) return '--';
        return '¥' + Number(n).toLocaleString();
      }

      // ===== 常规图表数据刷新（30s） =====
      function fetchCharts() {
        const d = today.value;

        fetch(API + '/overview.json?date=' + d)
          .then(r => r.json()).then(j => { if (j.ret) overview.value = j.data; });

        fetch(API + '/byHour.json?date=' + d)
          .then(r => r.json()).then(j => {
            if (!j.ret) return;
            const labels = j.data.map(x => String(x.hour).padStart(2, '0') + ':00');
            const values = j.data.map(x => x.cnt);
            if (chartHourly) {
              chartHourly.data.labels = labels;
              chartHourly.data.datasets[0].data = values;
              chartHourly.update('none');
            }
          });

        fetch(API + '/byStatus.json?date=' + d)
          .then(r => r.json()).then(j => {
            if (!j.ret || !j.data.length) return;
            const labels = j.data.map(x => x.name);
            const values = j.data.map(x => x.cnt);
            if (chartStatus) {
              chartStatus.data.labels = labels;
              chartStatus.data.datasets[0].data = values;
              chartStatus.update('none');
            }
          });

        fetch(API + '/byStation.json?date=' + d)
          .then(r => r.json()).then(j => {
            if (!j.ret) return;
            const labels = j.data.map(x => x.station);
            const values = j.data.map(x => x.cnt);
            if (chartStation) {
              chartStation.data.labels = labels;
              chartStation.data.datasets[0].data = values;
              chartStation.update('none');
            }
          });
      }

      // ===== 中国地图数据刷新（1h） =====
      function fetchMapData() {
        const d = today.value;
        fetch(API + '/provinceCongestion.json?date=' + d)
          .then(r => r.json()).then(j => {
            if (!j.ret || !chinaMapChart) return;
            const data = j.data;
            // 构建 province → {level, color, topStations} 映射
            const mapData = [];
            data.forEach(p => {
              mapData.push({
                name: p.province,
                value: p.level,
                level: p.level,
                color: p.color,
                topStations: p.topStations || []
              });
            });
            chinaMapChart.setOption({
              series: [{
                data: mapData
              }]
            });
          });
      }

      onMounted(() => {
        // ===== Chart.js 图表初始化 =====
        if (typeof Chart === 'undefined') {
          console.error('Chart.js not loaded, skipping chart init');
        } else {
          try {
            const ctx1 = document.getElementById('chartHourly');
            if (ctx1) {
              chartHourly = new Chart(ctx1.getContext('2d'), {
                type: 'bar',
                data: {
                  labels: Array.from({ length: 24 }, (_, i) => String(i).padStart(2, '0') + ':00'),
                  datasets: [{
                    label: '订单数', data: [],
                    backgroundColor: '#C41E3A',
                    borderColor: '#1A1A1A', borderWidth: 2,
                    borderRadius: 0
                  }]
                },
                options: {
                  responsive: true, maintainAspectRatio: false,
                  plugins: { legend: { display: false } },
                  scales: {
                    x: { grid: { display: false }, ticks: { font: { size: 10 } } },
                    y: { beginAtZero: true, ticks: { stepSize: 1, font: { size: 10 } } }
                  }
                }
              });
            }
          } catch(e) { console.error('chartHourly init failed:', e); }

          try {
            const ctx2 = document.getElementById('chartStatus');
            if (ctx2) {
              chartStatus = new Chart(ctx2.getContext('2d'), {
                type: 'pie',
                data: {
                  labels: [], datasets: [{
                    data: [], backgroundColor: CHART_COLORS,
                    borderColor: '#FFFFFF', borderWidth: 2
                  }]
                },
                options: {
                  responsive: true, maintainAspectRatio: false,
                  plugins: {
                    legend: { position: 'bottom', labels: { font: { size: 10 }, padding: 12 } }
                  }
                }
              });
            }
          } catch(e) { console.error('chartStatus init failed:', e); }

          try {
            const ctx3 = document.getElementById('chartStation');
            if (ctx3) {
              chartStation = new Chart(ctx3.getContext('2d'), {
                type: 'bar',
                data: {
                  labels: [], datasets: [{
                    label: '订单数', data: [],
                    backgroundColor: '#2B5F8A',
                    borderColor: '#1A1A1A', borderWidth: 2,
                    borderRadius: 0
                  }]
                },
                options: {
                  indexAxis: 'y',
                  responsive: true, maintainAspectRatio: false,
                  plugins: { legend: { display: false } },
                  scales: {
                    x: { beginAtZero: true, ticks: { stepSize: 1, font: { size: 10 } } },
                    y: { ticks: { font: { size: 10 } } }
                  }
                }
              });
            }
          } catch(e) { console.error('chartStation init failed:', e); }
        }

        // ===== ECharts 中国地图初始化 =====
        if (typeof echarts !== 'undefined') {
          try {
            const mapDom = document.getElementById('chinaMap');
            if (mapDom) {
              chinaMapChart = echarts.init(mapDom);

              // 加载中国 GeoJSON 并注册地图
              fetch('https://geo.datav.aliyun.com/areas_v3/bound/100000_full.json')
                .then(r => r.json())
                .then(geoJson => {
                  echarts.registerMap('china', geoJson);
                  chinaGeoLoaded = true;

                  chinaMapChart.setOption({
                    tooltip: {
                      trigger: 'item',
                      backgroundColor: '#1A1A1A',
                      borderColor: '#C41E3A',
                      borderWidth: 2,
                      textStyle: { color: '#F5F0E8', fontSize: 12 },
                      formatter: function(params) {
                        if (!params.data || params.data.value === undefined) {
                          return '<b>' + params.name + '</b><br/>暂无数据';
                        }
                        var level = params.data.level;
                        var color = CONGEST_COLORS[level];
                        var label = CONGEST_LABELS[level];
                        var html = '<b>' + params.name + '</b> — <span style="color:' + color + ';font-weight:800">' + label + '</span>';
                        var stations = params.data.topStations;
                        if (stations && stations.length) {
                          html += '<br/><hr style="border-color:rgba(255,255,255,0.15);margin:4px 0">';
                          stations.forEach(function(s) {
                            var sl = CONGEST_LABELS[s.level] || '';
                            html += '<br/>' + s.station + '：' + s.cnt + ' 单 <span style="color:' + (CONGEST_COLORS[s.level]||'#999') + '">' + sl + '</span>';
                          });
                        }
                        return html;
                      }
                    },
                    visualMap: {
                      show: true,
                      type: 'piecewise',
                      pieces: [
                        { value: 2, label: '爆满', color: '#cb2431' },
                        { value: 1, label: '繁忙', color: '#b08800' },
                        { value: 0, label: '正常', color: '#22863a' }
                      ],
                      left: 12,
                      bottom: 12,
                      textStyle: { color: '#1A1A1A', fontSize: 10, fontWeight: 700 },
                      itemWidth: 14,
                      itemHeight: 10
                    },
                    series: [{
                      type: 'map',
                      map: 'china',
                      roam: true,
                      zoom: 1.2,
                      center: [104.5, 36],
                      label: {
                        show: true,
                        color: '#1A1A1A',
                        fontSize: 9,
                        fontWeight: 700
                      },
                      emphasis: {
                        label: { show: true, fontSize: 12, fontWeight: 900 },
                        itemStyle: { areaColor: '#F0D78C', borderColor: '#1A1A1A', borderWidth: 3 }
                      },
                      itemStyle: {
                        borderColor: '#FFFFFF',
                        borderWidth: 2,
                        areaColor: '#E5E0D8'
                      },
                      data: []
                    }]
                  });

                  // 地图渲染完成后拉第一次数据
                  fetchMapData();
                  setTimeout(function() { chinaMapChart.resize(); }, 200);
                })
                .catch(function(err) { console.error('China GeoJSON load failed:', err); });
            }
          } catch(e) { console.error('ECharts init failed:', e); }
        } else {
          console.error('ECharts not loaded, skipping map init');
        }

        // ===== 启动定时刷新 =====
        fetchCharts();
        timer30s = setInterval(fetchCharts, 30000);       // 常规图表 30s
        timerHourly = setInterval(fetchMapData, 3600000); // 中国地图 1h
      });

      onUnmounted(() => {
        if (timer30s) clearInterval(timer30s);
        if (timerHourly) clearInterval(timerHourly);
        if (chinaMapChart) chinaMapChart.dispose();
      });

      return { today, overview, fmtMoney };
    }
  }).mount('#app');
</script>
