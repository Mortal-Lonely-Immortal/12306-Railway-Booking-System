import matplotlib.pyplot as plt
import matplotlib.patches as patches
from matplotlib.patches import FancyBboxPatch

# 设置中文字体
plt.rcParams['font.sans-serif'] = ['SimHei', 'Microsoft YaHei']
plt.rcParams['axes.unicode_minus'] = False

def create_er_diagram():
    fig, ax = plt.subplots(figsize=(14, 10))
    ax.set_xlim(0, 14)
    ax.set_ylim(0, 10)
    ax.axis('off')
    
    # 定义实体框的绘制函数
    def draw_entity(x, y, width, height, title, attributes, is_weak=False):
        # 绘制实体框
        box = FancyBboxPatch((x, y), width, height,
                            boxstyle="round,pad=0.1",
                            linewidth=2,
                            edgecolor='#2c3e50',
                            facecolor='#ecf0f1')
        ax.add_patch(box)
        
        # 绘制标题
        ax.text(x + width/2, y + height - 0.3, title,
                ha='center', va='center', fontsize=12, fontweight='bold',
                color='#2c3e50')
        
        # 绘制分隔线
        ax.plot([x + 0.2, x + width - 0.2], [y + height - 0.6, y + height - 0.6],
                color='#bdc3c7', linewidth=1)
        
        # 绘制属性
        for i, attr in enumerate(attributes):
            y_pos = y + height - 0.9 - i * 0.35
            ax.text(x + 0.3, y_pos, attr, ha='left', va='center',
                    fontsize=9, color='#34495e')
    
    # 定义联系的绘制函数
    def draw_relation(x1, y1, x2, y2, label1='1', label2='n'):
        # 绘制连线
        ax.plot([x1, x2], [y1, y2], color='#7f8c8d', linewidth=1.5)
        # 绘制基数标签
        mid_x = (x1 + x2) / 2
        mid_y = (y1 + y2) / 2
        ax.text(mid_x - 0.3, mid_y + 0.1, label1, fontsize=10, fontweight='bold', color='#e74c3c')
        ax.text(mid_x + 0.3, mid_y + 0.1, label2, fontsize=10, fontweight='bold', color='#e74c3c')
    
    # 用户实体
    user_attrs = ['user_id (PK)', 'username', 'password_hash', 'real_name', 'email', 'phone', 'create_time', 'status']
    draw_entity(5.5, 8, 3, 2.5, '用户 (User)', user_attrs)
    
    # 账户实体
    account_attrs = ['account_id (PK)', 'user_id (FK)', 'account_name', 'account_type', 'balance', 'initial_balance', 'bank_name', 'credit_limit']
    draw_entity(1, 5, 3, 2.8, '账户 (Account)', account_attrs)
    
    # 交易记录实体
    trans_attrs = ['trans_id (PK)', 'user_id (FK)', 'account_id (FK)', 'category_id (FK)', 'trans_type', 'amount', 'trans_time', 'remark', 'target_account_id']
    draw_entity(5.5, 4.5, 3.5, 3, '交易记录 (Transaction)', trans_attrs)
    
    # 分类实体
    cat_attrs = ['category_id (PK)', 'user_id (FK)', 'category_name', 'category_type', 'parent_id', 'is_system', 'sort_order']
    draw_entity(10, 5, 3, 2.5, '分类 (Category)', cat_attrs)
    
    # 预算实体
    budget_attrs = ['budget_id (PK)', 'user_id (FK)', 'category_id (FK)', 'budget_amount', 'budget_month', 'create_time']
    draw_entity(1, 1.5, 3, 2, '预算 (Budget)', budget_attrs)
    
    # 资产负债实体
    asset_attrs = ['asset_id (PK)', 'user_id (FK)', 'item_name', 'item_type', 'item_category', 'amount', 'record_date', 'create_time']
    draw_entity(10, 1.5, 3, 2.5, '资产负债 (AssetLiability)', asset_attrs)
    
    # 绘制联系
    # 用户 - 账户 (1:n)
    draw_relation(5.5, 8, 2.5, 7, '1', 'n')
    ax.text(3.5, 7.8, '拥有', fontsize=10, color='#27ae60')
    
    # 用户 - 交易记录 (1:n)
    draw_relation(7, 7.5, 7, 7.5, '1', 'n')
    ax.plot([7, 7], [7.5, 7.5], color='#7f8c8d', linewidth=1.5)
    ax.text(7.2, 7, '产生', fontsize=10, color='#27ae60')
    
    # 用户 - 分类 (1:n)
    draw_relation(8.5, 8, 11.5, 7, '1', 'n')
    ax.text(9.5, 7.8, '自定义', fontsize=10, color='#27ae60')
    
    # 用户 - 预算 (1:n)
    draw_relation(5.5, 8, 2.5, 3.5, '1', 'n')
    ax.text(3, 5.5, '设置', fontsize=10, color='#27ae60')
    
    # 用户 - 资产负债 (1:n)
    draw_relation(8.5, 8, 11.5, 4, '1', 'n')
    ax.text(10, 5.5, '记录', fontsize=10, color='#27ae60')
    
    # 账户 - 交易记录 (1:n)
    draw_relation(4, 6.4, 5.5, 6, '1', 'n')
    ax.text(4.5, 6.5, '关联', fontsize=10, color='#27ae60')
    
    # 分类 - 交易记录 (1:n)
    draw_relation(10, 6.4, 9, 6, '1', 'n')
    ax.text(9.2, 6.5, '归属', fontsize=10, color='#27ae60')
    
    # 分类 - 预算 (1:n)
    draw_relation(10, 5, 4, 3.5, '1', 'n')
    ax.text(6.5, 4, '对应', fontsize=10, color='#27ae60')
    
    # 添加标题
    ax.text(7, 9.5, '个人金融管理系统 E-R图', ha='center', va='center',
            fontsize=16, fontweight='bold', color='#2c3e50')
    
    # 添加图例说明
    ax.text(1, 0.5, '说明：PK=主键  FK=外键  1:n=一对多关系',
            ha='left', va='center', fontsize=9, color='#7f8c8d')
    
    plt.tight_layout()
    plt.savefig('C:\\Users\\cbr\\IdeaProjects\\WebProject\\next12306\\er_diagram.png',
                dpi=300, bbox_inches='tight', facecolor='white')
    plt.close()
    print("E-R图已生成：er_diagram.png")

if __name__ == '__main__':
    create_er_diagram()
