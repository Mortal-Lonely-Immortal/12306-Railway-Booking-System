from docx import Document
from docx.shared import Inches, Pt
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.oxml.ns import qn

def create_finance_report():
    doc = Document()
    
    # 设置默认字体
    doc.styles['Normal'].font.name = '宋体'
    doc.styles['Normal']._element.rPr.rFonts.set(qn('w:eastAsia'), '宋体')
    doc.styles['Normal'].font.size = Pt(12)
    
    # 封面
    title = doc.add_heading('数据库设计实训大作业', 0)
    title.alignment = WD_ALIGN_PARAGRAPH.CENTER
    
    subtitle = doc.add_heading('——个人金融管理系统数据库设计', 1)
    subtitle.alignment = WD_ALIGN_PARAGRAPH.CENTER
    
    doc.add_paragraph()
    doc.add_paragraph()
    doc.add_paragraph()
    
    # 学生信息表
    table = doc.add_table(rows=4, cols=2)
    table.style = 'Table Grid'
    info = [
        ('学    号', '2024XXXXXX'),
        ('姓    名', 'XXX'),
        ('班    级', '计算机科学与技术242班'),
        ('完成日期', '2026年6月')
    ]
    for i, (k, v) in enumerate(info):
        table.rows[i].cells[0].text = k
        table.rows[i].cells[1].text = v
        for cell in table.rows[i].cells:
            for p in cell.paragraphs:
                p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    
    doc.add_page_break()
    
    # 目录
    doc.add_heading('目  录', level=1)
    toc = [
        '一、数据库项目简介',
        '二、数据库设计需求分析',
        '三、数据库概念设计（E-R图）',
        '四、数据库逻辑设计（关系模式）',
        '五、数据库物理设计（索引）',
        '六、数据库实现和调试',
        '七、总结'
    ]
    for item in toc:
        doc.add_paragraph(item)
    
    doc.add_page_break()
    
    # 第一章
    doc.add_heading('一、数据库项目简介', level=1)
    
    doc.add_heading('1.1 项目背景', level=2)
    doc.add_paragraph('随着居民收入水平提升与个人理财意识增强，用户对个人收支记录、资产负债管理、预算控制及财务数据分析的需求日益迫切。传统手工记账方式效率低下且难以进行多维度统计分析，因此开发一套个人金融管理系统，通过数据库技术实现个人财务数据的规范化存储与高效管理，具有重要的实用价值。')
    
    doc.add_heading('1.2 系统目标', level=2)
    doc.add_paragraph('实现用户收支流水的完整记录与分类管理；支持多账户（现金、银行卡、信用卡、电子钱包）统一管理；提供预算设置与执行监控功能；支持资产负债统计与净值计算；提供多维度财务报表与趋势分析。')
    
    doc.add_heading('1.3 功能范围', level=2)
    doc.add_paragraph('用户与账户管理、收支交易记录、收支分类管理、预算管理、资产负债管理、财务统计与查询。')
    
    # 第二章
    doc.add_heading('二、数据库设计需求分析', level=1)
    
    doc.add_heading('2.1 业务需求描述', level=2)
    doc.add_paragraph('1. 用户管理：系统支持多用户注册，每个用户独立管理自己的财务数据，保证数据隔离与隐私安全。')
    doc.add_paragraph('2. 账户管理：用户可创建多个资金账户（储蓄卡、信用卡、现金、支付宝等），记录账户初始余额、账户类型、开户机构等信息。')
    doc.add_paragraph('3. 交易记录：记录每一笔收入或支出，包含交易金额、时间、分类、账户、备注等信息。')
    doc.add_paragraph('4. 分类管理：预设通用收支分类（如餐饮、交通、工资、理财收益等），支持用户自定义分类。')
    doc.add_paragraph('5. 预算管理：用户可按月度设置各分类的支出预算，系统自动统计预算执行情况。')
    doc.add_paragraph('6. 资产负债：记录固定资产、投资、负债等信息，定期更新并计算个人净资产。')
    
    doc.add_heading('2.2 数据字典', level=2)
    doc.add_paragraph('系统包含6张核心数据表：用户信息表、账户信息表、收支分类表、交易记录表、预算表、资产负债表。')
    
    # 用户表数据字典
    doc.add_paragraph('（1）用户信息表（user_info）：')
    table = doc.add_table(rows=1, cols=5)
    table.style = 'Table Grid'
    headers = ['数据项名', '数据类型', '长度', '约束', '说明']
    for i, h in enumerate(headers):
        table.rows[0].cells[i].text = h
    
    user_data = [
        ('user_id', 'INT', '11', '主键、自增', '用户唯一标识'),
        ('username', 'VARCHAR', '50', '非空、唯一', '用户名'),
        ('password_hash', 'VARCHAR', '255', '非空', '加密后的密码'),
        ('real_name', 'VARCHAR', '30', '-', '真实姓名'),
        ('email', 'VARCHAR', '100', '唯一', '邮箱地址'),
        ('phone', 'VARCHAR', '20', '-', '手机号码'),
        ('create_time', 'DATETIME', '-', '非空', '注册时间'),
        ('status', 'TINYINT', '1', '默认1', '状态：1正常 0禁用'),
    ]
    for data in user_data:
        row = table.add_row()
        for i, val in enumerate(data):
            row.cells[i].text = val
    
    doc.add_paragraph()
    
    # 交易表数据字典
    doc.add_paragraph('（2）交易记录表（transaction）：')
    table = doc.add_table(rows=1, cols=5)
    table.style = 'Table Grid'
    for i, h in enumerate(headers):
        table.rows[0].cells[i].text = h
    
    trans_data = [
        ('trans_id', 'BIGINT', '20', '主键、自增', '交易流水号'),
        ('user_id', 'INT', '11', '外键、非空', '用户ID'),
        ('account_id', 'INT', '11', '外键、非空', '账户ID'),
        ('category_id', 'INT', '11', '外键、非空', '收支分类ID'),
        ('trans_type', 'TINYINT', '1', '非空', '交易类型：1收入 2支出 3转账'),
        ('amount', 'DECIMAL', '12,2', '非空', '交易金额'),
        ('trans_time', 'DATETIME', '-', '非空', '交易时间'),
        ('remark', 'VARCHAR', '200', '-', '交易备注'),
        ('target_account_id', 'INT', '11', '-', '目标账户ID（转账用）'),
    ]
    for data in trans_data:
        row = table.add_row()
        for i, val in enumerate(data):
            row.cells[i].text = val
    
    doc.add_heading('2.3 数据流图', level=2)
    
    doc.add_heading('（1）顶层数据流图（0层）', level=3)
    doc.add_picture('C:\\Users\\cbr\\IdeaProjects\\WebProject\\next12306\\dfd_level0.png', width=Inches(6))
    p = doc.add_paragraph('图2-1 个人金融管理系统顶层数据流图')
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    
    doc.add_heading('（2）1层数据流图', level=3)
    doc.add_picture('C:\\Users\\cbr\\IdeaProjects\\WebProject\\next12306\\dfd_level1.png', width=Inches(6.5))
    p = doc.add_paragraph('图2-2 个人金融管理系统1层数据流图')
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    
    # 第三章
    doc.add_heading('三、数据库概念设计（E-R图）', level=1)
    
    doc.add_heading('3.1 实体识别', level=2)
    doc.add_paragraph('系统包含以下核心实体：用户（User）、账户（Account）、分类（Category）、交易记录（Transaction）、预算（Budget）、资产负债（AssetLiability）。')
    
    doc.add_heading('3.2 实体联系说明', level=2)
    doc.add_paragraph('用户 - 账户：一对多（1:n），一个用户可拥有多个账户；')
    doc.add_paragraph('用户 - 交易记录：一对多（1:n），一个用户有多条交易记录；')
    doc.add_paragraph('账户 - 交易记录：一对多（1:n），一个账户对应多笔交易；')
    doc.add_paragraph('分类 - 交易记录：一对多（1:n），一个分类下有多笔交易；')
    doc.add_paragraph('用户 - 分类：一对多（1:n），用户可自定义分类；')
    doc.add_paragraph('用户 - 预算：一对多（1:n），一个用户可设置多条预算；')
    doc.add_paragraph('分类 - 预算：一对多（1:n），每个分类每月可设一条预算；')
    doc.add_paragraph('用户 - 资产负债：一对多（1:n），一个用户有多条资产负债记录。')
    
    doc.add_heading('3.3 E-R图', level=2)
    doc.add_picture('C:\\Users\\cbr\\IdeaProjects\\WebProject\\next12306\\er_diagram.png', width=Inches(6.5))
    p = doc.add_paragraph('图3-1 个人金融管理系统E-R图')
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    
    # 第四章
    doc.add_heading('四、数据库逻辑设计（关系模式）', level=1)
    
    doc.add_heading('4.1 关系模式定义', level=2)
    doc.add_paragraph('根据E-R图向关系模型转换规则，得到以下关系模式：')
    
    doc.add_paragraph('1. 用户关系')
    doc.add_paragraph('user_info（user_id, username, password_hash, real_name, email, phone, create_time, update_time, status）')
    
    doc.add_paragraph('2. 账户关系')
    doc.add_paragraph('account（account_id, user_id, account_name, account_type, balance, initial_balance, bank_name, credit_limit, create_time, remark）')
    doc.add_paragraph('外键 user_id 参照 user_info(user_id)')
    
    doc.add_paragraph('3. 收支分类关系')
    doc.add_paragraph('category（category_id, user_id, category_name, category_type, parent_id, is_system, sort_order）')
    
    doc.add_paragraph('4. 交易记录关系')
    doc.add_paragraph('transaction（trans_id, user_id, account_id, category_id, trans_type, amount, trans_time, remark, create_time, update_time, target_account_id）')
    
    doc.add_paragraph('5. 预算关系')
    doc.add_paragraph('budget（budget_id, user_id, category_id, budget_amount, budget_month, create_time, update_time）')
    
    doc.add_paragraph('6. 资产负债关系')
    doc.add_paragraph('asset_liability（asset_id, user_id, item_name, item_type, item_category, amount, record_date, remark, create_time）')
    
    doc.add_heading('4.2 范式分析', level=2)
    doc.add_paragraph('第一范式（1NF）：所有字段均为原子性，不可再分，满足1NF。')
    doc.add_paragraph('第二范式（2NF）：所有非主键字段完全依赖于主键，不存在部分依赖，满足2NF。')
    doc.add_paragraph('第三范式（3NF）：非主键字段之间不存在传递依赖，各表字段仅依赖于主键，满足3NF。')
    doc.add_paragraph('数据库设计达到第三范式，有效减少了数据冗余，保证了数据一致性。')
    
    # 第五章
    doc.add_heading('五、数据库物理设计（索引）', level=1)
    
    doc.add_heading('5.1 存储引擎与字符集', level=2)
    doc.add_paragraph('存储引擎：InnoDB（支持事务、外键、行级锁，适合金融数据场景）')
    doc.add_paragraph('字符集：utf8mb4（支持完整Unicode，包含emoji等特殊字符）')
    doc.add_paragraph('排序规则：utf8mb4_unicode_ci')
    
    doc.add_heading('5.2 索引设计', level=2)
    doc.add_paragraph('交易记录表是查询最频繁的表，建立了多维度联合索引：')
    
    table = doc.add_table(rows=1, cols=4)
    table.style = 'Table Grid'
    idx_headers = ['索引名称', '索引类型', '索引字段', '说明']
    for i, h in enumerate(idx_headers):
        table.rows[0].cells[i].text = h
    
    idx_data = [
        ('PRIMARY', '主键索引', 'trans_id', '主键自增'),
        ('idx_user_time', '联合索引', 'user_id, trans_time', '用户按时间范围查询交易（最常用）'),
        ('idx_account_time', '联合索引', 'account_id, trans_time', '按账户+时间查询'),
        ('idx_category_time', '联合索引', 'category_id, trans_time', '按分类统计'),
        ('idx_user_category', '联合索引', 'user_id, category_id', '用户按分类统计支出'),
    ]
    for data in idx_data:
        row = table.add_row()
        for i, val in enumerate(data):
            row.cells[i].text = val
    
    doc.add_paragraph()
    doc.add_paragraph('索引设计原则：高频查询优先建立联合索引；遵循最左前缀原则；控制索引数量，兼顾读写性能；外键字段自动创建索引。')
    
    # 第六章
    doc.add_heading('六、数据库实现和调试', level=1)
    
    doc.add_heading('6.1 数据库与表的建立', level=2)
    doc.add_paragraph('使用MySQL数据库，创建personal_finance数据库，建立用户表、账户表、分类表、交易记录表、预算表、资产负债表共6张数据表。所有表使用InnoDB存储引擎，utf8mb4字符集。表结构严格按照数据字典定义，设置主键、外键、唯一约束等。')
    
    doc.add_heading('6.2 权限设置', level=2)
    doc.add_paragraph('创建应用账号finance_app，授予SELECT、INSERT、UPDATE、DELETE权限；创建只读报表账号finance_report，仅授予SELECT权限，实现最小权限原则，保障数据库安全。')
    
    doc.add_heading('6.3 增删改查实例', level=2)
    doc.add_paragraph('实现了完整的增删改查操作：')
    doc.add_paragraph('• 新增：用户注册、添加账户、记录交易、设置预算')
    doc.add_paragraph('• 查询：账户余额查询、交易明细查询、分类统计查询、预算执行情况查询')
    doc.add_paragraph('• 更新：修改交易记录、调整预算金额')
    doc.add_paragraph('• 删除：删除交易记录、删除账户')
    doc.add_paragraph('转账等涉及多表数据变更的操作使用数据库事务保证原子性，确保数据一致性。')
    
    # 第七章
    doc.add_heading('七、总结', level=1)
    
    doc.add_heading('7.1 设计经验总结', level=2)
    doc.add_paragraph('1. 需求分析是基础：数据库设计的首要环节是充分调研业务需求，明确实体间关系。个人金融系统核心是"账户-交易-分类"三者的关联，初期准确识别这一核心关系，后续设计就有了清晰主线。')
    doc.add_paragraph('2. 范式与性能的平衡：严格遵循第三范式可以减少数据冗余，但在实际场景中需要适当权衡。例如交易表中冗余user_id字段，虽然可通过账户表关联查询，但冗余后大幅提升了查询性能，符合金融系统高频查询的特点。')
    doc.add_paragraph('3. 索引设计的针对性：索引不是越多越好。交易表是写入最频繁的表，过多索引会降低写入性能。设计时围绕最核心的查询场景建立联合索引，兼顾了查询效率与写入性能。')
    
    doc.add_heading('7.2 遇到的问题与解决方案', level=2)
    table = doc.add_table(rows=1, cols=2)
    table.style = 'Table Grid'
    table.rows[0].cells[0].text = '问题'
    table.rows[0].cells[1].text = '解决方案'
    problems = [
        ('转账交易数据不一致', '使用数据库事务保证原子性'),
        ('系统分类与自定义分类共存', '分类表user_id设为可空，NULL表示系统公共分类'),
        ('多用户数据隔离', '所有业务表带user_id字段，查询强制加入user_id条件'),
        ('收支统计查询慢', '建立(user_id, trans_time)联合索引'),
    ]
    for p, s in problems:
        row = table.add_row()
        row.cells[0].text = p
        row.cells[1].text = s
    
    doc.add_heading('7.3 收获与改进方向', level=2)
    doc.add_paragraph('主要收获：掌握了从需求分析到物理实现的完整数据库设计流程；理解了E-R图向关系模式转换的方法与范式设计原则；学会了结合业务场景进行索引优化与性能考量；认识到事务与数据一致性在金融场景中的重要性。')
    doc.add_paragraph('后续改进方向：增加周期性记账功能；增加数据归档机制，历史交易数据分表存储；增加操作日志表，记录所有数据变更；引入报表汇总表，预计算月度/年度统计数据；增加数据备份与恢复策略。')
    
    # 保存文档
    doc.save('C:\\Users\\cbr\\IdeaProjects\\WebProject\\next12306\\个人金融管理系统数据库设计.docx')
    print('Word文档生成成功！')

if __name__ == '__main__':
    create_finance_report()
