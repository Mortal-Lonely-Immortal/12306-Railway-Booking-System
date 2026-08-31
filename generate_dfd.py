import matplotlib.pyplot as plt
import matplotlib.patches as patches
from matplotlib.patches import FancyBboxPatch, FancyArrowPatch

# 设置中文字体
plt.rcParams['font.sans-serif'] = ['SimHei', 'Microsoft YaHei']
plt.rcParams['axes.unicode_minus'] = False

def create_dfd_diagram():
    fig, ax = plt.subplots(figsize=(12, 8))
    ax.set_xlim(0, 12)
    ax.set_ylim(0, 8)
    ax.axis('off')
    
    # 绘制外部实体（矩形）
    def draw_external_entity(x, y, width, height, text):
        box = patches.Rectangle((x, y), width, height,
                               linewidth=2, edgecolor='#2c3e50', facecolor='#d5dbdb')
        ax.add_patch(box)
        ax.text(x + width/2, y + height/2, text,
                ha='center', va='center', fontsize=11, fontweight='bold')
    
    # 绘制处理过程（圆角矩形）
    def draw_process(x, y, width, height, text):
        box = FancyBboxPatch((x, y), width, height,
                            boxstyle="round,pad=0.1",
                            linewidth=2, edgecolor='#2980b9', facecolor='#d6eaf8')
        ax.add_patch(box)
        ax.text(x + width/2, y + height/2, text,
                ha='center', va='center', fontsize=11, fontweight='bold', color='#1a5276')
    
    # 绘制数据存储（开口矩形）
    def draw_data_store(x, y, width, height, text):
        # 上下两条线
        ax.plot([x, x + width], [y, y], color='#27ae60', linewidth=2)
        ax.plot([x, x + width], [y + height, y + height], color='#27ae60', linewidth=2)
        ax.text(x + width/2, y + height/2, text,
                ha='center', va='center', fontsize=10, color='#1e8449')
    
    # 绘制数据流箭头
    def draw_flow(x1, y1, x2, y2, label='', direction='forward'):
        arrow = FancyArrowPatch((x1, y1), (x2, y2),
                               arrowstyle='->', linewidth=1.5, color='#7f8c8d',
                               mutation_scale=15)
        ax.add_patch(arrow)
        if label:
            mid_x = (x1 + x2) / 2
            mid_y = (y1 + y2) / 2
            ax.text(mid_x, mid_y + 0.15, label, ha='center', va='bottom',
                    fontsize=9, color='#566573',
                    bbox=dict(boxstyle='round,pad=0.2', facecolor='white', edgecolor='none', alpha=0.8))
    
    # 顶层数据流图
    # 外部实体
    draw_external_entity(0.5, 3.5, 2, 1, '用户')
    
    # 处理过程
    draw_process(4.5, 3.5, 3, 1, '个人金融\n管理系统')
    
    # 外部实体（输出）
    draw_external_entity(9, 3.5, 2.5, 1, '财务报表\n统计结果')
    
    # 数据流
    draw_flow(2.5, 4, 4.5, 4, '财务数据\n(交易/账户)')
    draw_flow(7.5, 4, 9, 4, '查询结果\n报表数据')
    
    # 添加标题
    ax.text(6, 7.5, '个人金融管理系统 顶层数据流图 (0层DFD)',
            ha='center', va='center', fontsize=14, fontweight='bold', color='#2c3e50')
    
    plt.tight_layout()
    plt.savefig('C:\\Users\\cbr\\IdeaProjects\\WebProject\\next12306\\dfd_level0.png',
                dpi=300, bbox_inches='tight', facecolor='white')
    plt.close()
    print("顶层DFD已生成：dfd_level0.png")

def create_dfd_level1():
    fig, ax = plt.subplots(figsize=(14, 10))
    ax.set_xlim(0, 14)
    ax.set_ylim(0, 10)
    ax.axis('off')
    
    # 绘制外部实体（矩形）
    def draw_external_entity(x, y, width, height, text):
        box = patches.Rectangle((x, y), width, height,
                               linewidth=2, edgecolor='#2c3e50', facecolor='#d5dbdb')
        ax.add_patch(box)
        ax.text(x + width/2, y + height/2, text,
                ha='center', va='center', fontsize=11, fontweight='bold')
    
    # 绘制处理过程（圆角矩形）
    def draw_process(x, y, width, height, text, num=''):
        box = FancyBboxPatch((x, y), width, height,
                            boxstyle="round,pad=0.1",
                            linewidth=2, edgecolor='#2980b9', facecolor='#d6eaf8')
        ax.add_patch(box)
        if num:
            ax.text(x + 0.3, y + height - 0.3, num,
                    ha='left', va='top', fontsize=12, fontweight='bold', color='#1a5276')
        ax.text(x + width/2, y + height/2, text,
                ha='center', va='center', fontsize=10, fontweight='bold', color='#1a5276')
    
    # 绘制数据存储（开口矩形）
    def draw_data_store(x, y, width, height, text):
        ax.plot([x, x + width], [y, y], color='#27ae60', linewidth=2)
        ax.plot([x, x + width], [y + height, y + height], color='#27ae60', linewidth=2)
        ax.text(x + width/2, y + height/2, text,
                ha='center', va='center', fontsize=9, color='#1e8449')
    
    # 绘制数据流箭头
    def draw_flow(x1, y1, x2, y2, label='', label_pos='above'):
        arrow = FancyArrowPatch((x1, y1), (x2, y2),
                               arrowstyle='->', linewidth=1.5, color='#7f8c8d',
                               mutation_scale=15)
        ax.add_patch(arrow)
        if label:
            mid_x = (x1 + x2) / 2
            mid_y = (y1 + y2) / 2
            offset = 0.15 if label_pos == 'above' else -0.15
            va = 'bottom' if label_pos == 'above' else 'top'
            ax.text(mid_x, mid_y + offset, label, ha='center', va=va,
                    fontsize=8.5, color='#566573',
                    bbox=dict(boxstyle='round,pad=0.2', facecolor='white', edgecolor='none', alpha=0.9))
    
    # 外部实体
    draw_external_entity(0.5, 7, 2, 1, '用户')
    
    # 处理过程
    draw_process(4, 8, 2.5, 1, '账户管理', '1.0')
    draw_process(7, 8, 2.5, 1, '交易记账', '2.0')
    draw_process(10, 8, 2.5, 1, '预算管理', '3.0')
    draw_process(5.5, 4.5, 3, 1, '统计分析', '4.0')
    
    # 数据存储
    draw_data_store(1, 2, 2.5, 0.6, '用户信息表')
    draw_data_store(4, 2, 2.5, 0.6, '账户信息表')
    draw_data_store(7, 2, 2.5, 0.6, '交易记录表')
    draw_data_store(10, 2, 2.5, 0.6, '预算表')
    draw_data_store(6, 0.5, 2.5, 0.6, '资产负债表')
    
    # 数据流
    # 用户到各处理
    draw_flow(2.5, 7.5, 4, 8.5, '账户信息')
    draw_flow(2.5, 7, 7, 8.5, '交易数据')
    draw_flow(2.5, 6.5, 10, 8.5, '预算设置')
    draw_flow(2.5, 6, 5.5, 5, '查询请求')
    
    # 处理到数据存储
    draw_flow(5.25, 8, 2.25, 2.6, '用户数据', 'below')
    draw_flow(5.25, 8, 5.25, 2.6, '账户数据')
    draw_flow(8.25, 8, 8.25, 2.6, '交易数据')
    draw_flow(11.25, 8, 11.25, 2.6, '预算数据')
    
    # 统计分析到各数据存储
    draw_flow(5.5, 4.5, 2.25, 2.6, '读取')
    draw_flow(7, 4.5, 5.25, 2.6, '读取')
    draw_flow(7, 4.5, 8.25, 2.6, '读取')
    draw_flow(8.5, 4.5, 11.25, 2.6, '读取')
    draw_flow(7, 4.5, 7.25, 1.1, '读取')
    
    # 统计分析输出
    draw_flow(8.5, 5, 12.5, 6.5, '统计报表')
    
    # 输出实体
    draw_external_entity(11.5, 6, 2, 1, '统计报表')
    
    # 添加标题
    ax.text(7, 9.5, '个人金融管理系统 1层数据流图 (1层DFD)',
            ha='center', va='center', fontsize=14, fontweight='bold', color='#2c3e50')
    
    plt.tight_layout()
    plt.savefig('C:\\Users\\cbr\\IdeaProjects\\WebProject\\next12306\\dfd_level1.png',
                dpi=300, bbox_inches='tight', facecolor='white')
    plt.close()
    print("1层DFD已生成：dfd_level1.png")

if __name__ == '__main__':
    create_dfd_diagram()
    create_dfd_level1()
