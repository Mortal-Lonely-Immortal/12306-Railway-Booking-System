from docx import Document
from docx.shared import Inches, Pt, RGBColor
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.oxml.ns import qn
from docx.enum.table import WD_TABLE_ALIGNMENT

def create_next12306_report():
    doc = Document()
    
    # 设置默认字体
    doc.styles['Normal'].font.name = '宋体'
    doc.styles['Normal']._element.rPr.rFonts.set(qn('w:eastAsia'), '宋体')
    doc.styles['Normal'].font.size = Pt(12)
    
    # 设置标题样式
    for i in range(1, 4):
        style = doc.styles[f'Heading {i}']
        style.font.name = '黑体'
        style._element.rPr.rFonts.set(qn('w:eastAsia'), '黑体')
        style.font.color.rgb = RGBColor(0, 0, 0)
    
    # ==================== 封面 ====================
    
    # 学校名称
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    run = p.add_run('青岛科技大学')
    run.font.name = '黑体'
    run._element.rPr.rFonts.set(qn('w:eastAsia'), '黑体')
    run.font.size = Pt(28)
    run.bold = True
    
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    run = p.add_run('Qingdao University of Science & Technology')
    run.font.size = Pt(14)
    run.font.name = 'Times New Roman'
    
    doc.add_paragraph()
    doc.add_paragraph()
    doc.add_paragraph()
    
    # 课程大作业标题
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    run = p.add_run('课程大作业')
    run.font.name = '黑体'
    run._element.rPr.rFonts.set(qn('w:eastAsia'), '黑体')
    run.font.size = Pt(36)
    run.bold = True
    
    doc.add_paragraph()
    
    # 副标题
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    run = p.add_run('12306火车票预订管理系统')
    run.font.name = '黑体'
    run._element.rPr.rFonts.set(qn('w:eastAsia'), '黑体')
    run.font.size = Pt(24)
    run.bold = True
    
    doc.add_paragraph()
    doc.add_paragraph()
    doc.add_paragraph()
    
    # 学生信息表
    table = doc.add_table(rows=7, cols=4)
    table.style = 'Table Grid'
    table.alignment = WD_TABLE_ALIGNMENT.CENTER
    
    info = [
        ('学生姓名', '陈泊融', '学    号', '2024XXXXXX'),
        ('', '', '', ''),
        ('', '', '', ''),
        ('学    院', '信息学院', '年    级', '2024级'),
        ('专    业', '计算机科学与技术', '', ''),
        ('课程名称', '数据库设计实训', '', ''),
        ('完成日期', '2026年6月26日', '', ''),
    ]
    
    for i, row_data in enumerate(info):
        for j, val in enumerate(row_data):
            cell = table.rows[i].cells[j]
            cell.text = val
            for p in cell.paragraphs:
                p.alignment = WD_ALIGN_PARAGRAPH.CENTER
                for run in p.runs:
                    run.font.size = Pt(12)
    
    # 合并单元格
    table.rows[0].cells[1].merge(table.rows[2].cells[1])  # 姓名
    table.rows[0].cells[3].merge(table.rows[2].cells[3])  # 学号
    table.rows[3].cells[1].merge(table.rows[3].cells[3])  # 学院年级行
    table.rows[4].cells[1].merge(table.rows[4].cells[3])  # 专业
    table.rows[5].cells[1].merge(table.rows[5].cells[3])  # 课程名称
    table.rows[6].cells[1].merge(table.rows[6].cells[3])  # 完成日期
    
    doc.add_page_break()
    
    # ==================== 学术诚信声明 ====================
    
    p = doc.add_heading('学术诚信声明', level=1)
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    
    doc.add_paragraph()
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('本人郑重声明：所呈交的作业是本人在老师的指导下，独立进行研究工作所取得的成果，所有数据、图片资料均真实可靠。除文中已经注明引用的内容外，本论文不包含任何其他个人或集体已经发表或撰写过的作品或成果。对本文的研究做出重要贡献的个人和集体，均已在文中以明确方式标明。本人完全意识到本声明的法律结果由本人承担。')
    
    doc.add_paragraph()
    doc.add_paragraph()
    doc.add_paragraph()
    
    # 签名表
    table = doc.add_table(rows=3, cols=3)
    table.style = 'Table Grid'
    
    signatures = [
        ('作者签名：', '签名日期：', '2026年6月26日'),
        ('作者签名：', '签名日期：', '2026年6月26日'),
        ('作者签名：', '签名日期：', '2026年6月26日'),
    ]
    
    for i, row_data in enumerate(signatures):
        for j, val in enumerate(row_data):
            table.rows[i].cells[j].text = val
    
    doc.add_page_break()
    
    # ==================== 摘要 ====================
    
    p = doc.add_heading('摘  要', level=1)
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('随着中国铁路客运的快速发展，火车票预订已成为人们出行的重要环节。12306作为全国统一的铁路票务平台，承载着日均千万级的票务查询与预订需求，是典型的高并发、大数据量、强一致性的Web管理系统。本文设计并实现了一个基于Spring Boot的12306火车票预订管理系统，旨在为用户提供便捷、高效的火车票预订服务，同时为管理员提供完善的后台管理功能。')
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('本系统由用户端和管理端两部分组成。用户端支持用户注册登录、实名认证、车次查询、余票搜索、在线预订、订单管理、乘车人管理等功能；管理端提供数据分析仪表盘、车次管理、车站管理、用户管理、座位生成与发布等功能。系统采用分库分表架构，使用Sharding-JDBC实现座位数据的水平分片，结合Redis缓存、Elasticsearch全文检索、RabbitMQ消息队列等技术，有效提升了系统的并发处理能力和查询性能。数据库采用MySQL 8.0，设计了7个数据库共12张数据表，涵盖省份、城市、车站、车次、用户、乘车人、订单、座位等核心业务实体，通过合理的索引设计和分库分表策略，保障了系统的数据一致性和查询效率。')
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('通过该系统的设计与实现，不仅能够满足用户日常火车票预订的需求，提升用户购票体验，还能够为铁路票务系统的高并发架构设计提供参考，具有重要的实践意义和应用价值。')
    
    doc.add_paragraph()
    
    p = doc.add_paragraph()
    p.add_run('关键词：').bold = True
    p.add_run('火车票预订系统；Spring Boot；分库分表；数据库设计；MySQL')
    
    doc.add_page_break()
    
    # ==================== Abstract ====================
    
    p = doc.add_heading('Abstract', level=1)
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('With the rapid development of China\'s railway passenger transport, train ticket booking has become an important part of people\'s travel. As a unified national railway ticketing platform, 12306 carries tens of millions of ticket query and booking demands every day, which is a typical Web management system with high concurrency, large data volume, and strong consistency. This paper designs and implements a 12306 train ticket booking management system based on Spring Boot, aiming to provide users with convenient and efficient train ticket booking services, while providing administrators with comprehensive background management functions.')
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('The system consists of two parts: user end and management end. The user end supports user registration and login, real-name authentication, train query, remaining ticket search, online booking, order management, and passenger management. The management end provides data analysis dashboard, train management, station management, user management, seat generation and release functions. The system adopts a database sharding architecture, uses Sharding-JDBC to implement horizontal sharding of seat data, and combines Redis cache, Elasticsearch full-text search, RabbitMQ message queue and other technologies to effectively improve the system\'s concurrent processing capability and query performance. The database uses MySQL 8.0, with 7 databases and 12 data tables, covering core business entities such as provinces, cities, stations, trains, users, passengers, orders, and seats. Through reasonable index design and database sharding strategies, the system\'s data consistency and query efficiency are guaranteed.')
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('Through the design and implementation of this system, it can not only meet users\' daily train ticket booking needs and improve user ticket purchasing experience, but also provide reference for the high-concurrency architecture design of railway ticketing systems, which has important practical significance and application value.')
    
    doc.add_paragraph()
    
    p = doc.add_paragraph()
    p.add_run('Keywords: ').bold = True
    p.add_run('Train Ticket Booking System; Spring Boot; Database Sharding; Database Design; MySQL')
    
    doc.add_page_break()
    
    # ==================== 目录 ====================
    
    p = doc.add_heading('目  录', level=1)
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    
    toc_items = [
        ('1 引言', '1'),
        ('1.1 系统背景', '1'),
        ('1.2 主要意义', '2'),
        ('1.3 本章小结', '3'),
        ('2 12306火车票预订系统分析与设计', '4'),
        ('2.1 总体功能设计', '4'),
        ('2.2 前台操作功能设计', '4'),
        ('2.2.1 注册登录模块', '4'),
        ('2.2.2 车次查询模块', '5'),
        ('2.2.3 订单模块', '6'),
        ('2.2.4 乘车人管理模块', '6'),
        ('2.3 后台管理功能设计', '7'),
        ('2.3.1 用户管理模块', '7'),
        ('2.3.2 车次管理模块', '8'),
        ('2.3.3 订单管理模块', '9'),
        ('2.3.4 数据分析模块', '10'),
        ('2.4 核心技术架构设计', '11'),
        ('2.5 数据库设计', '12'),
        ('2.5.1 概念设计', '12'),
        ('2.5.2 逻辑设计', '15'),
        ('2.7 本章小结', '19'),
        ('3 12306火车票预订系统实现', '20'),
        ('3.1 系统实现环境', '20'),
        ('3.2 前台操作功能实现', '20'),
        ('3.2.1 注册登录实现', '20'),
        ('3.2.2 车次查询实现', '21'),
        ('3.2.3 订单实现', '22'),
        ('3.2.4 乘车人管理实现', '23'),
        ('3.3 后台管理模块实现', '24'),
        ('3.3.1 用户管理实现', '24'),
        ('3.3.2 车次管理实现', '25'),
        ('3.3.3 订单管理实现', '26'),
        ('3.3.4 数据分析实现', '27'),
        ('3.5 本章小结', '28'),
        ('4 12306火车票预订系统的测试', '28'),
        ('4.1 测试目标', '28'),
        ('4.2 功能测试', '28'),
        ('4.3 本章小结', '32'),
        ('5 结论与展望', '33'),
        ('参考文献', '34'),
        ('致  谢', '35'),
        ('附录', '36'),
        ('F1 代码', '36'),
        ('F2 文件结构与说明', '37'),
        ('F3 其他材料', '38'),
    ]
    
    for item, page in toc_items:
        p = doc.add_paragraph()
        if item.startswith(('1 ', '2 ', '3 ', '4 ', '5 ')) or item in ['参考文献', '致  谢', '附录']:
            run = p.add_run(item)
            run.bold = True
            run.font.size = Pt(12)
        elif item.startswith(('1.', '2.', '3.', '4.', '5.')) and item.count('.') == 1:
            p.paragraph_format.left_indent = Pt(24)
            run = p.add_run(item)
            run.font.size = Pt(12)
        elif item.startswith('F'):
            p.paragraph_format.left_indent = Pt(24)
            run = p.add_run(item)
            run.font.size = Pt(12)
        else:
            p.paragraph_format.left_indent = Pt(48)
            run = p.add_run(item)
            run.font.size = Pt(12)
    
    doc.add_page_break()
    
    # ==================== 第1章 引言 ====================
    
    doc.add_heading('1 引言', level=1)
    
    doc.add_heading('1.1 系统背景', level=2)
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('铁路客运是中国最重要的公共交通方式之一，日均发送旅客超千万人次。随着中国高速铁路网络的不断完善和发展，铁路出行已成为广大旅客的首选方式。12306作为全国统一的铁路票务平台，承载着车次查询、余票展示、在线预订、订单管理、支付退款等核心业务，是典型的高并发、大数据量、强一致性的Web管理系统。')
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('近年来，随着互联网技术的快速发展和移动支付的普及，线上购票已成为旅客购票的主要方式。然而，在节假日等出行高峰期，12306系统往往面临着巨大的访问压力，系统并发处理能力和数据一致性成为了系统设计的关键挑战。如何设计一个高性能、高可用、高一致性的铁路票务系统，成为了数据库设计和系统架构领域的重要研究课题。')
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('本课程设计以12306为蓝本，构建一个简化但完整的火车票预订Web管理系统，涵盖用户端（车次搜索、余票查询、在线预订、订单管理）和管理端（数据分析仪表盘、车次/车站/用户管理），综合运用Spring Boot、MyBatis、Redis、Elasticsearch、RabbitMQ等相关技术栈，重点研究数据库设计与分库分表策略，为高并发票务系统的设计提供实践参考。')
    
    doc.add_heading('1.2 主要意义', level=2)
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('12306火车票预订管理系统的设计与实现，具有重要的理论意义和实践价值：')
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('第一，提升用户购票体验。通过优化的数据库设计和查询算法，用户可以快速查询车次信息和余票情况，实现在线预订和订单管理，大大缩短了购票时间，提升了用户的购票体验。系统支持省市区三级联动查询、多条件筛选、余票实时展示等功能，为用户提供了便捷、高效的购票服务。')
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('第二，探索高并发系统的数据库设计方案。铁路票务系统是典型的高并发场景，在节假日高峰期往往面临着每秒数万次的查询和预订请求。通过分库分表、缓存优化、消息队列等技术的应用，可以有效提升系统的并发处理能力，为类似高并发系统的数据库设计提供参考。')
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('第三，实践数据库设计的完整流程。从需求分析、概念设计、逻辑设计到物理实现，完整实践了数据库设计的全流程。通过实体关系分析、范式设计、索引优化、分库分表等技术的应用，深入理解了数据库设计的核心原则和方法，提升了数据库设计和优化的实践能力。')
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('第四，为铁路票务管理提供数据支撑。后台管理系统提供了丰富的数据分析功能，包括订单统计、客流分析、热门线路等，为铁路部门的运营决策提供了数据支持，有助于优化运力配置，提升铁路运输效率。')
    
    doc.add_heading('1.3 本章小结', level=2)
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('本章主要介绍了12306火车票预订管理系统的开发背景和研究意义。首先阐述了铁路客运在我国公共交通中的重要地位，以及12306票务系统面临的高并发挑战；然后从用户体验、技术探索、实践能力和数据支撑四个方面分析了系统开发的主要意义；最后说明了本系统的技术路线和主要功能，为后续的系统设计与实现奠定了基础。')
    
    doc.add_page_break()
    
    # ==================== 第2章 系统分析与设计 ====================
    
    doc.add_heading('2 12306火车票预订系统分析与设计', level=1)
    
    doc.add_heading('2.1 总体功能设计', level=2)
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('12306火车票预订管理系统是一个基于Spring Boot构建的综合性票务管理平台，提供了车次查询、余票预订、订单管理、用户管理等多种功能。为了满足不同用户的需求，系统将用户分为普通用户和管理员两种角色，并分别提供了相应的功能模块。系统采用前后端分离的架构设计，前端使用Vue 3和JSP实现用户交互，后端基于Spring Boot和MyBatis提供数据服务，通过RESTful API实现前后端数据交互。')
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('系统总体功能分为用户端和管理端两大部分，并配套完善的中间件和数据层支撑。用户端主要面向普通旅客，提供注册登录、车次查询、余票搜索、在线预订、订单管理、乘车人管理、实名认证、AI智能订票助手等功能；管理端主要面向系统管理员，提供数据分析仪表盘、车次管理、车站管理、用户管理、座位管理、城市管理等功能。系统整体功能结构如图2-1所示。')
    
    # 插入总体功能架构图
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    run = p.add_run()
    run.add_picture('C:\\Users\\cbr\\IdeaProjects\\WebProject\\next12306\\diagram_overall_fixed.png', width=Inches(6.5))
    
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p.add_run('图2-1  系统总体功能架构图')
    
    doc.add_heading('2.2 前台操作功能设计', level=2)
    
    doc.add_heading('2.2.1 注册登录模块', level=2)
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('用户注册登录模块是系统的入口模块，用户需要先注册账号并登录后才能使用系统的完整功能。注册时用户需要提供手机号、密码、昵称等信息，系统会对用户信息进行校验，确保手机号的唯一性。登录时用户输入手机号和密码，系统通过BCrypt算法验证密码的正确性，验证通过后将用户信息存入Session中，实现用户的登录状态保持。')
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('为了保障用户账户安全，系统采用了多种安全措施：密码使用BCrypt算法进行哈希存储，不存储明文密码；登录失败次数过多时会进行验证码校验，防止暴力破解；所有POST请求都需要携带CSRF Token，防止跨站请求伪造攻击。系统登录的流程如图2-2所示。')
    
    # 插入注册登录流程图
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    run = p.add_run()
    run.add_picture('C:\\Users\\cbr\\IdeaProjects\\WebProject\\next12306\\diagram_login_fixed.png', width=Inches(5))
    
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p.add_run('图2-2  注册登录流程图')
    
    doc.add_heading('2.2.2 车次查询模块', level=2)
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('车次查询模块是用户最常用的功能模块，用户可以通过选择出发站、到达站和出行日期来查询符合条件的车次信息。系统支持省市区三级联动选择车站，用户可以先选择省份，再选择城市，最后选择具体的车站，大大提升了车站选择的便捷性。')
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('车次查询功能采用了多级缓存架构来提升查询性能：首先查询Elasticsearch获取车次列表，然后从Redis中获取车次详情和余票信息，最后回源到MySQL数据库进行数据补全。通过这种多级缓存架构，可以有效降低数据库的查询压力，提升系统的响应速度。查询结果会展示车次号、车型、出发时间、到达时间、历时、各座位等级的余票数和票价等信息，用户可以根据自己的需求选择合适的车次。车票查询的完整流程如图2-4所示。')
    
    # 插入车票查询流程图
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    run = p.add_run()
    run.add_picture('C:\\Users\\cbr\\IdeaProjects\\WebProject\\next12306\\diagram_ticket_search_fixed.png', width=Inches(5))
    
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p.add_run('图2-4  车票查询流程图')
    
    doc.add_heading('2.2.3 抢票下单模块', level=2)
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('订单模块是系统的核心业务模块，用户选择车次和乘车人后，可以提交订单进行购票。下单时系统会先锁定座位，防止超售，然后创建订单记录，订单状态为"待支付"。用户需要在30分钟内完成支付，超时未支付的订单会自动取消，释放锁定的座位。')
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('订单超时取消功能通过RabbitMQ的死信队列和TTL机制实现。订单创建时会发送一条延时消息，30分钟后消息进入死信队列，消费者接收到消息后检查订单状态，如果仍为待支付状态则自动取消订单并释放座位。这种异步处理方式避免了定时轮询带来的性能损耗，保证了订单超时处理的准确性和及时性。抢票下单的完整流程如图2-3所示。')
    
    # 插入抢票下单流程图
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    run = p.add_run()
    run.add_picture('C:\\Users\\cbr\\IdeaProjects\\WebProject\\next12306\\diagram_order_fixed.png', width=Inches(4.5))
    
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p.add_run('图2-3  抢票下单流程图')
    
    doc.add_heading('2.2.5 乘车人管理模块', level=2)
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('乘车人管理模块允许用户添加和管理常用乘车人信息，包括姓名、身份证号、联系方式等。一个用户可以添加多个乘车人，下单时可以选择多个乘车人批量购票。为了保护用户隐私，身份证号在展示时会进行脱敏处理，只显示前3位和后3位，中间用星号代替。')
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('系统还支持实名认证功能，用户需要提供真实姓名和身份证号进行实名认证，未实名认证的用户不能进行购票操作。实名认证信息会进行加密存储，保障用户的个人信息安全。用户与乘车人之间通过中间表实现多对多关联关系，如图2-7所示。')
    
    # 插入乘车人管理关系图
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    run = p.add_run()
    run.add_picture('C:\\Users\\cbr\\IdeaProjects\\WebProject\\next12306\\diagram_traveller_fixed.png', width=Inches(5.5))
    
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p.add_run('图2-7  乘车人管理关系图')
    
    doc.add_heading('2.2.6 AI智能订票助手模块', level=2)
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('AI智能订票助手是系统的特色功能模块，基于大语言模型实现自然语言交互的订票服务。用户可以通过聊天窗口用自然语言描述自己的出行需求，AI助手会自动理解用户意图，并调用相应的功能接口完成查询和预订操作。')
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('AI助手支持Function Calling功能，内置5个工具函数：查询车次、预订车票、列出乘车人、查询订单、取消车票。系统会根据用户的问题自动判断是否需要调用工具，以及调用哪个工具，最多支持5轮多轮对话，确保复杂需求也能准确完成。AI智能订票助手的架构如图2-8所示。')
    
    # 插入AI智能订票助手架构图
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    run = p.add_run()
    run.add_picture('C:\\Users\\cbr\\IdeaProjects\\WebProject\\next12306\\diagram_ai_assistant_fixed.png', width=Inches(5.5))
    
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p.add_run('图2-8  AI智能订票助手架构图')
    
    doc.add_heading('2.3 后台管理功能设计', level=2)
    
    doc.add_heading('2.3.1 管理员登录模块', level=2)
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('管理员登录模块是后台管理系统的入口，只有具有管理员权限的用户才能登录后台管理系统。管理员登录时需要输入用户名和密码，系统会查询sys_user表进行验证，并检查role字段是否为1（管理员角色）。登录成功后，系统会创建Session保存管理员信息。')
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('系统通过AdminLoginFilter实现统一的登录拦截，未登录的用户访问受保护的页面时会自动跳转到登录页，访问JSON接口时会返回"请先登录"的错误提示。管理员登录的流程如图2-9所示。')
    
    # 插入管理员登录流程图
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    run = p.add_run()
    run.add_picture('C:\\Users\\cbr\\IdeaProjects\\WebProject\\next12306\\diagram_admin_login_fixed.png', width=Inches(5))
    
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p.add_run('图2-9  管理员登录流程图')
    
    doc.add_heading('2.3.2 数据分析仪表盘模块', level=2)
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('数据分析仪表盘模块是后台管理系统的首页，通过可视化图表的方式展示系统的运营数据，为管理员的决策提供数据支持。仪表盘基于ECharts图表库实现，包含5种类型的统计图表。')
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('概览卡片展示车次总数、用户总数、今日订单数、今日营收额等核心指标；按小时订单柱状图展示24小时订单分布情况；订单状态饼图展示待支付、已支付、超时取消、用户取消四种状态的占比；车站订单排行展示出发站TOP10的订单量排名；省份拥挤度热力图在全国地图上展示各省份的客流拥挤程度。数据分析仪表盘的图表类型如图2-10所示。')
    
    # 插入数据分析仪表盘图
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    run = p.add_run()
    run.add_picture('C:\\Users\\cbr\\IdeaProjects\\WebProject\\next12306\\diagram_dashboard_fixed.png', width=Inches(6))
    
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p.add_run('图2-10  数据分析仪表盘图表类型')
    
    doc.add_heading('2.3.3 城市管理模块', level=2)
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('城市管理模块提供城市信息的增删改查功能。管理员可以查看所有城市的列表，新增城市信息，修改已有城市信息，删除不再使用的城市。新增城市时需要选择所属省份，并进行重名检查，确保城市名称的唯一性。城市管理模块的功能结构如图2-11所示。')
    
    # 插入城市管理模块图
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    run = p.add_run()
    run.add_picture('C:\\Users\\cbr\\IdeaProjects\\WebProject\\next12306\\diagram_city_fixed.png', width=Inches(6))
    
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p.add_run('图2-11  城市管理模块功能结构图')
    
    doc.add_heading('2.3.4 车站管理模块', level=2)
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('车站管理模块提供车站信息的增删改查功能。管理员可以查看所有车站的列表，新增车站信息，修改已有车站信息，删除不再使用的车站。新增车站时需要选择所属城市。车站管理模块的功能结构如图2-12所示。')
    
    # 插入车站管理模块图
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    run = p.add_run()
    run.add_picture('C:\\Users\\cbr\\IdeaProjects\\WebProject\\next12306\\diagram_station_fixed.png', width=Inches(6))
    
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p.add_run('图2-12  车站管理模块功能结构图')
    
    doc.add_heading('2.3.5 车次管理模块', level=2)
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('车次管理模块提供车次信息的增删改查功能。管理员可以查看所有车次的列表，新增车次信息，修改已有车次信息，删除不再运营的车次。新增车次时需要设置车次号、始发站、终点站、车型等信息，系统会根据车次号前缀自动判断车型（G开头为高铁，D开头为动车，K开头为普快）。车次管理模块的功能结构如图2-13所示。')
    
    # 插入车次管理模块图
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    run = p.add_run()
    run.add_picture('C:\\Users\\cbr\\IdeaProjects\\WebProject\\next12306\\diagram_train_fixed.png', width=Inches(6))
    
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p.add_run('图2-13  车次管理模块功能结构图')
    
    doc.add_heading('2.3.6 车次经停管理模块', level=2)
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('车次经停管理模块用于管理每个车次的经停站信息。管理员可以查看某个车次的所有经停站列表，新增经停站，删除经停站。新增经停站时系统会自动递增站序，如果标记为终点站则会自动更新车次的起止站信息。每个经停站需要设置到站分钟、等待分钟、票价等信息。车次经停管理模块的功能结构如图2-14所示。')
    
    # 插入车次经停管理模块图
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    run = p.add_run()
    run.add_picture('C:\\Users\\cbr\\IdeaProjects\\WebProject\\next12306\\diagram_train_stop_fixed.png', width=Inches(6))
    
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p.add_run('图2-14  车次经停管理模块功能结构图')
    
    doc.add_heading('2.3.7 座位管理模块', level=2)
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('座位管理模块是后台管理系统的核心模块之一，用于管理车次的座位库存。管理员可以通过多条件分页搜索座位，支持按车次ID、日期、状态、车厢号、排号、座位号等条件进行筛选。')
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('系统支持座位的批量生成功能，根据车型的座位布局自动生成全部座位记录，CRH2型列车有1222个座位，CRH5型列车有1244个座位，生成时采用分区并行批量插入以提升性能。批量发布功能可以将选中的座位状态从未发布（0）改为已放票（1），发布后用户端就可以查询到余票并进行预订。座位管理模块的功能结构如图2-15所示。')
    
    # 插入座位管理模块图
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    run = p.add_run()
    run.add_picture('C:\\Users\\cbr\\IdeaProjects\\WebProject\\next12306\\diagram_seat_fixed.png', width=Inches(6))
    
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p.add_run('图2-15  座位管理模块功能结构图')
    
    doc.add_heading('2.3.8 乘客/用户管理模块', level=2)
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('乘客/用户管理模块用于管理系统中的乘客信息和注册用户信息。管理员可以查看所有乘客和用户的列表，新增、修改、删除乘客和用户信息。乘客信息主要用于乘车人管理，用户信息主要用于系统登录和订单管理。乘客/用户管理模块的功能结构如图2-16所示。')
    
    # 插入乘客/用户管理模块图
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    run = p.add_run()
    run.add_picture('C:\\Users\\cbr\\IdeaProjects\\WebProject\\next12306\\diagram_user_manage_fixed.png', width=Inches(5))
    
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p.add_run('图2-16  乘客/用户管理模块功能结构图')
    
    doc.add_heading('2.4 配套中间件功能设计', level=2)
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('12306火车票预订管理系统采用了先进的分布式架构设计，综合运用了多种主流中间件技术，以满足高并发、大数据量的业务场景需求。系统主要使用了四种中间件：Redis缓存、RabbitMQ消息队列、Canal数据同步、Elasticsearch搜索引擎。')
    
    doc.add_heading('2.4.1 Redis缓存', level=3)
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('Redis是系统的核心缓存组件，用于缓存热点数据，降低数据库的查询压力，提升系统的响应速度。Redis在系统中有四种主要应用场景：')
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('（1）车次详情缓存：使用Hash结构存储车次的基本信息和经停明细，缓存键为TN_{车次名}。')
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('（2）座位状态标记：使用HSET标记座位的占用状态，field为车厢_排_座_出发站_到达站，value为"0"表示空闲，"1"表示已占用。')
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('（3）余票计数：使用HINCRBY原子增减余票数量，缓存键为{车次}_{日期}_Count，field为出发站_到达站。')
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('（4）座位详情：使用Hash结构存储座位ID、票价、发到时间等详细信息，缓存键为{车次}_{日期}_INFO。')
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('系统采用Cache-Aside缓存模式，先查Redis，命中则直接返回，未命中则查询MySQL并写回Redis。同时系统还实现了降级机制，当Redis不可用时自动降级到直接查询数据库，保证系统的可用性。Redis缓存的架构如图2-17所示。')
    
    # 插入Redis缓存架构图
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    run = p.add_run()
    run.add_picture('C:\\Users\\cbr\\IdeaProjects\\WebProject\\next12306\\diagram_redis_fixed.png', width=Inches(5.5))
    
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p.add_run('图2-17  Redis缓存架构图')
    
    doc.add_heading('2.4.2 RabbitMQ消息队列', level=3)
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('RabbitMQ是系统的消息队列组件，用于实现异步处理和解耦。系统中定义了五种消息主题：')
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('（1）ORDER_CREATE：订单创建通知消息。')
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('（2）ORDER_CANCEL：订单取消消息，用于释放座位。')
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('（3）ORDER_PAY_SUCCESS：支付成功通知消息。')
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('（4）ORDER_PAY_DELAY_CHECK：延时支付检查消息，通过死信队列和30分钟TTL实现订单超时自动取消。')
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('（5）SEAT_PLACE_ROLLBACK：座位回滚消息，用于订单取消失败时的重试，采用指数退避策略保证最终一致性。')
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('通过消息队列的异步处理方式，系统可以有效提升响应速度，同时保证关键业务的最终一致性。RabbitMQ消息队列的架构如图2-18所示。')
    
    # 插入RabbitMQ消息队列架构图
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    run = p.add_run()
    run.add_picture('C:\\Users\\cbr\\IdeaProjects\\WebProject\\next12306\\diagram_rabbitmq_fixed.png', width=Inches(6))
    
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p.add_run('图2-18  RabbitMQ消息队列架构图')
    
    doc.add_heading('2.4.3 Canal数据同步', level=3)
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('Canal是系统的数据同步组件，用于监听MySQL的binlog日志，将数据变更实时同步到Redis和Elasticsearch中，保证缓存和搜索数据与数据库的一致性。')
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('Canal主要同步两张表的数据：')
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('（1）train_seat表同步到Redis：监听座位状态变更，当座位状态更新为1（放票）时，在Redis中设置为空闲并增加余票计数；当座位状态更新为2（售出）时，在Redis中设置为已占用并减少余票计数。')
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('（2）train_number表同步到Redis和ES：监听车次信息变更，自动刷新Redis中的车次缓存，并重建Elasticsearch的站对索引。')
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('Canal数据同步具有异步无侵入的特点，业务代码无感知，模拟MySQL从库订阅binlog，对主库性能影响很小。Canal数据同步的架构如图2-19所示。')
    
    # 插入Canal数据同步架构图
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    run = p.add_run()
    run.add_picture('C:\\Users\\cbr\\IdeaProjects\\WebProject\\next12306\\diagram_canal_fixed.png', width=Inches(5.5))
    
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p.add_run('图2-19  Canal数据同步架构图')
    
    doc.add_heading('2.4.4 Elasticsearch搜索引擎', level=3)
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('Elasticsearch是系统的搜索引擎组件，用于实现车次的全文检索功能，提供高效的搜索体验。')
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('系统中创建了index-station_number索引，文档ID为{出发站ID}_{到达站ID}，值为逗号分隔的车次号列表。车次查询时首先走Elasticsearch，命中则直接返回车次列表，未命中则回退到MySQL查询。')
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('系统使用RestHighLevelClient客户端与Elasticsearch进行交互，索引同步通过Canal监听train_number表变更自动完成，使用Bulk API进行批量写入，提升同步效率。Elasticsearch搜索引擎的架构如图2-20所示。')
    
    # 插入Elasticsearch搜索引擎架构图
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    run = p.add_run()
    run.add_picture('C:\\Users\\cbr\\IdeaProjects\\WebProject\\next12306\\diagram_es_fixed.png', width=Inches(5.5))
    
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p.add_run('图2-20  Elasticsearch搜索引擎架构图')
    
    doc.add_heading('2.5 安全防护设计', level=2)
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('系统在设计和实现过程中充分考虑了安全性，采用了多种安全防护措施，保障系统和用户数据的安全。主要的安全防护措施包括以下几个方面：')
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('（1）密码加密：用户密码使用BCrypt算法进行哈希存储，不存储明文密码。验证密码时使用matches()方法进行比对，同时支持旧明文密码的自动升级。')
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('（2）会话认证：使用HttpSession维持用户登录态，通过统一的Filter进行登录拦截，RequestHolder通过ThreadLocal传递用户信息，保证线程安全。')
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('（3）角色授权：AdminLoginFilter检查sys_user表的role字段，只有role=1的用户才具有管理员权限，防止越权访问。')
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('（4）CSRF防护：随机生成Token存入Session，POST、PUT、DELETE等修改操作需要校验X-CSRF-TOKEN请求头，防止跨站请求伪造攻击。')
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('（5）SQL注入防护：MyBatis全局使用#{}预编译参数，零使用${}字符串拼接，从根本上防止SQL注入攻击。')
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('（6）敏感信息脱敏：身份证号等敏感信息在展示时进行脱敏处理，仅展示前3位和后3位，中间用4个星号代替，保护用户隐私。')
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('（7）白名单机制：LoginFilter和AdminLoginFilter都配置了公开路径白名单，白名单内的路径直接放行，不需要登录验证。')
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('通过以上多层次的安全防护措施，系统可以有效抵御常见的网络攻击，保障系统的稳定运行和用户数据的安全。安全防护设计的整体架构如图2-21所示。')
    
    # 插入安全防护设计架构图
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    run = p.add_run()
    run.add_picture('C:\\Users\\cbr\\IdeaProjects\\WebProject\\next12306\\diagram_security_fixed.png', width=Inches(6))
    
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p.add_run('图2-21  安全防护设计架构图')
    
    doc.add_heading('2.5 数据库设计', level=2)
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('数据库设计是系统设计的核心部分，本系统采用MySQL 8.0作为数据库管理系统，结合Sharding-JDBC实现分库分表，以满足大数据量和高并发的业务需求。系统共设计了7个数据库、12张逻辑表和50张座位分表，数据库整体架构如图2-22所示。')
    
    # 插入数据库分库分表架构图
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    run = p.add_run()
    run.add_picture('C:\\Users\\cbr\\IdeaProjects\\WebProject\\next12306\\diagram_database_fixed.png', width=Inches(6.5))
    
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p.add_run('图2-22  数据库分库分表架构图')
    
    doc.add_heading('2.5.1 概念设计', level=3)
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('数据库概念设计是数据库设计的第一阶段，主要任务是通过对用户需求进行综合、归纳与抽象，形成一个独立于具体DBMS的概念模型。本系统采用E-R图（实体-关系图）来描述数据库的概念模型。')
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('通过对系统需求的分析，识别出以下核心实体：')
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('1. 省份（Province）：描述省份信息，是行政区划的最高层级。包含属性：省份编号、省份名称、省份简称。其中省份编号为主键。')
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('2. 城市（City）：描述城市信息，隶属于省份。包含属性：城市编号、城市名称、所属省份编号。其中城市编号为主键，所属省份编号为外键，参照省份表的省份编号。')
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('3. 车站（Station）：描述火车站信息，隶属于城市。包含属性：车站编号、车站名称、所属城市编号。其中车站编号为主键，所属城市编号为外键，参照城市表的城市编号。')
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('4. 车次（TrainNumber）：描述列车基本信息。包含属性：车次编号、车次名称、始发站编号、始发城市编号、终点站编号、终点城市编号、车型、列车类型、座位总数。其中车次编号为主键，车次名称具有唯一性约束。')
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('5. 车次详情（TrainNumberDetail）：描述车次的经停站信息。包含属性：详情编号、车次编号、出发站编号、出发城市编号、到达站编号、到达城市编号、站序、相对出发分钟数、到站等待分钟、票价。其中详情编号为主键，车次编号为外键，参照车次表的车次编号。')
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('6. 用户（User）：描述系统注册用户信息。包含属性：用户编号、姓名、密码、手机号、邮箱、账号状态。其中用户编号为主键，姓名、手机号、邮箱均具有唯一性约束。')
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('7. 乘车人（Traveller）：描述乘车人信息。包含属性：乘车人编号、姓名、成人标识、性别、证件类型、证件号码、联系方式、地址、邮箱。其中乘车人编号为主键。')
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('8. 用户-乘车人关联（UserTraveller）：描述用户与乘车人之间的关联关系。包含属性：关联编号、用户编号、乘车人编号。其中关联编号为主键，用户编号和乘车人编号为外键。')
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('9. 管理员（SysUser）：描述系统管理员信息。包含属性：管理员编号、用户名、手机号、邮箱、密码、部门编号、状态、备注、操作者、操作时间、操作IP。其中管理员编号为主键。')
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('10. 订单（Order）：描述订单主表信息。包含属性：订单编号、订单号、日期、用户编号、车次编号、出发站编号、到达站编号、发车时间、到达时间、总金额、订单状态、退款状态、创建时间、过期时间、更新时间。其中订单编号为主键，订单号具有唯一性约束。')
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('11. 订单明细（OrderDetail）：描述订单明细信息，每个乘车人对应一条订单明细。包含属性：明细编号、子订单号、主订单号、日期、用户编号、乘车人编号、车次编号、出发站编号、到达站编号、车厢号、排号、座位号、座位等级、发车时间、到达时间、票价、展示编号、状态、创建时间、过期时间、更新时间。其中明细编号为主键，子订单号具有唯一性约束。')
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('12. 座位（Seat）：描述座位库存信息。包含属性：座位编号、日期、用户编号、乘车人编号、车次编号、车厢号、排号、座位号、座位等级、发车时间、到达时间、票价、展示编号、状态、出发站编号、到达站编号。其中座位编号为主键。')
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('实体之间的主要关系包括：省份与城市是一对多关系，城市与车站是一对多关系，车次与车次详情是一对多关系，用户与订单是一对多关系，订单与订单明细是一对多关系，用户与乘车人是多对多关系（通过用户-乘车人关联表实现），车次与座位是一对多关系。系统整体E-R图如图2-23所示。')
    
    # 插入E-R图
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    run = p.add_run()
    run.add_picture('C:\\Users\\cbr\\IdeaProjects\\WebProject\\next12306\\er_diagram.png', width=Inches(6.5))
    
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p.add_run('图2-23  系统E-R图')
    
    doc.add_heading('2.5.2 逻辑设计', level=3)
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('数据库的逻辑设计是指在数据库建立前，进行数据库结构的规划和设计，包括数据库表的设计、关系设计、数据模型设计等。逻辑设计的主要任务是将概念设计阶段产生的E-R图转换为具体DBMS支持的关系数据模型，并进行优化。')
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('本系统采用MySQL 8.0作为数据库管理系统，根据E-R图转换为关系模式，共设计了12张数据表，分布在7个数据库中。下面对各表的结构进行详细说明。')
    
    # 1. 省份表
    doc.add_paragraph('1. 省份表（train_province）')
    p = doc.add_paragraph()
    p.add_run('省份表用于存储省份/直辖市的基础信息，是行政区划字典的最高层级。')
    
    table = doc.add_table(rows=1, cols=6)
    table.style = 'Table Grid'
    headers = ['字段名', '主键', '数据类型', '长度', '允许空', '字段描述']
    for i, h in enumerate(headers):
        table.rows[0].cells[i].text = h
        table.rows[0].cells[i].paragraphs[0].runs[0].bold = True
    
    province_data = [
        ('id', '√', 'int', '11', '×', '省份编号'),
        ('name', '', 'varchar', '20', '×', '省/直辖市名称'),
        ('short_name', '', 'varchar', '10', '×', '省份简称'),
    ]
    for data in province_data:
        row = table.add_row()
        for i, val in enumerate(data):
            row.cells[i].text = val
    
    doc.add_paragraph()
    
    # 2. 城市表
    doc.add_paragraph('2. 城市表（train_city）')
    p = doc.add_paragraph()
    p.add_run('城市表用于存储城市信息，隶属于省份，构成行政区划的第二层级。')
    
    table = doc.add_table(rows=1, cols=6)
    table.style = 'Table Grid'
    for i, h in enumerate(headers):
        table.rows[0].cells[i].text = h
        table.rows[0].cells[i].paragraphs[0].runs[0].bold = True
    
    city_data = [
        ('id', '√', 'int', '11', '×', '城市编号'),
        ('name', '', 'varchar', '20', '×', '城市名称'),
        ('province_id', '', 'int', '11', '×', '所属省份'),
    ]
    for data in city_data:
        row = table.add_row()
        for i, val in enumerate(data):
            row.cells[i].text = val
    
    doc.add_paragraph()
    
    # 3. 车站表
    doc.add_paragraph('3. 车站表（train_station）')
    p = doc.add_paragraph()
    p.add_run('车站表用于存储火车站信息，隶属于城市，构成行政区划的第三层级。')
    
    table = doc.add_table(rows=1, cols=6)
    table.style = 'Table Grid'
    for i, h in enumerate(headers):
        table.rows[0].cells[i].text = h
        table.rows[0].cells[i].paragraphs[0].runs[0].bold = True
    
    station_data = [
        ('id', '√', 'int', '11', '×', '站点编号'),
        ('name', '', 'varchar', '20', '×', '站点名称'),
        ('city_id', '', 'int', '11', '×', '城市id'),
    ]
    for data in station_data:
        row = table.add_row()
        for i, val in enumerate(data):
            row.cells[i].text = val
    
    doc.add_paragraph()
    
    # 4. 车次表
    doc.add_paragraph('4. 车次表（train_number）')
    p = doc.add_paragraph()
    p.add_run('车次表用于存储列车的基本信息，包括车次号、始发站、终点站、车型等。')
    
    table = doc.add_table(rows=1, cols=6)
    table.style = 'Table Grid'
    for i, h in enumerate(headers):
        table.rows[0].cells[i].text = h
        table.rows[0].cells[i].paragraphs[0].runs[0].bold = True
    
    number_data = [
        ('id', '√', 'int', '11', '×', '车次编号'),
        ('name', '', 'varchar', '20', '×', '车次'),
        ('from_station_id', '', 'int', '11', '×', '始发站'),
        ('from_city_id', '', 'int', '11', '×', '始发城市'),
        ('to_station_id', '', 'int', '11', '×', '终点站'),
        ('to_city_id', '', 'int', '11', '×', '终点城市'),
        ('train_type', '', 'varchar', '10', '×', '车型，CRH2/CRH5'),
        ('type', '', 'smallint', '6', '×', '1高铁 2动车 3特快 4普快'),
        ('seat_num', '', 'int', '11', '×', '座位总数'),
    ]
    for data in number_data:
        row = table.add_row()
        for i, val in enumerate(data):
            row.cells[i].text = val
    
    doc.add_paragraph()
    
    # 5. 车次详情表
    doc.add_paragraph('5. 车次详情表（train_number_detail）')
    p = doc.add_paragraph()
    p.add_run('车次详情表用于存储车次的经停站信息，每个经停站对应一条记录，包含站序、到站时间、票价等信息。')
    
    table = doc.add_table(rows=1, cols=6)
    table.style = 'Table Grid'
    for i, h in enumerate(headers):
        table.rows[0].cells[i].text = h
        table.rows[0].cells[i].paragraphs[0].runs[0].bold = True
    
    detail_data = [
        ('id', '√', 'int', '20', '×', '详情编号'),
        ('train_number_id', '', 'int', '11', '×', '车次ID'),
        ('from_station_id', '', 'int', '11', '×', '出发站'),
        ('from_city_id', '', 'int', '11', '×', '出发城市'),
        ('to_station_id', '', 'int', '11', '×', '到达站'),
        ('to_city_id', '', 'int', '11', '×', '到达城市'),
        ('station_index', '', 'int', '11', '×', '站序'),
        ('relative_minute', '', 'int', '11', '×', '相对出发分钟数'),
        ('wait_minute', '', 'int', '11', '×', '到站等待分钟'),
        ('money', '', 'varchar', '50', '×', '价格'),
    ]
    for data in detail_data:
        row = table.add_row()
        for i, val in enumerate(data):
            row.cells[i].text = val
    
    doc.add_paragraph()
    
    # 6. 用户表
    doc.add_paragraph('6. 用户表（train_user）')
    p = doc.add_paragraph()
    p.add_run('用户表用于存储系统注册用户的基本信息，包括姓名、密码、联系方式等。')
    
    table = doc.add_table(rows=1, cols=6)
    table.style = 'Table Grid'
    for i, h in enumerate(headers):
        table.rows[0].cells[i].text = h
        table.rows[0].cells[i].paragraphs[0].runs[0].bold = True
    
    user_data = [
        ('id', '√', 'bigint', '20', '×', '用户编号'),
        ('name', '', 'varchar', '100', '×', '姓名'),
        ('password', '', 'varchar', '100', '×', '密码'),
        ('telephone', '', 'varchar', '20', '×', '手机号'),
        ('mail', '', 'varchar', '50', '×', '邮箱'),
        ('status', '', 'int', '11', '×', '0申请中 1通过 2禁用'),
    ]
    for data in user_data:
        row = table.add_row()
        for i, val in enumerate(data):
            row.cells[i].text = val
    
    doc.add_paragraph()
    
    # 7. 乘车人表
    doc.add_paragraph('7. 乘车人表（train_traveller）')
    p = doc.add_paragraph()
    p.add_run('乘车人表用于存储乘车人的详细信息，包括姓名、证件类型、证件号码等。')
    
    table = doc.add_table(rows=1, cols=6)
    table.style = 'Table Grid'
    for i, h in enumerate(headers):
        table.rows[0].cells[i].text = h
        table.rows[0].cells[i].paragraphs[0].runs[0].bold = True
    
    traveller_data = [
        ('id', '√', 'bigint', '20', '×', '乘车人编号'),
        ('name', '', 'varchar', '20', '×', '姓名'),
        ('adult_flag', '', 'tinyint', '4', '×', '0成人 1儿童'),
        ('sex', '', 'tinyint', '4', '×', '0未知 1男 2女'),
        ('id_type', '', 'smallint', '6', '×', '0未知 1身份证 2护照'),
        ('id_number', '', 'varchar', '50', '×', '证件号码'),
        ('contact', '', 'varchar', '20', '×', '联系方式'),
        ('address', '', 'varchar', '100', '×', '地址'),
        ('email', '', 'varchar', '50', '×', '邮箱'),
    ]
    for data in traveller_data:
        row = table.add_row()
        for i, val in enumerate(data):
            row.cells[i].text = val
    
    doc.add_paragraph()
    
    # 8. 用户-乘车人关联表
    doc.add_paragraph('8. 用户-乘车人关联表（train_user_traveller）')
    p = doc.add_paragraph()
    p.add_run('用户-乘车人关联表用于实现用户与乘车人之间的多对多关系，一个用户可以添加多个乘车人。')
    
    table = doc.add_table(rows=1, cols=6)
    table.style = 'Table Grid'
    for i, h in enumerate(headers):
        table.rows[0].cells[i].text = h
        table.rows[0].cells[i].paragraphs[0].runs[0].bold = True
    
    ut_data = [
        ('id', '√', 'bigint', '20', '×', '关联编号'),
        ('user_id', '', 'bigint', '20', '×', '用户编号'),
        ('traveller_id', '', 'bigint', '20', '×', '乘车人编号'),
    ]
    for data in ut_data:
        row = table.add_row()
        for i, val in enumerate(data):
            row.cells[i].text = val
    
    doc.add_paragraph()
    
    # 9. 管理员表
    doc.add_paragraph('9. 管理员表（sys_user）')
    p = doc.add_paragraph()
    p.add_run('管理员表用于存储系统管理员的信息，包括用户名、密码、权限等。')
    
    table = doc.add_table(rows=1, cols=6)
    table.style = 'Table Grid'
    for i, h in enumerate(headers):
        table.rows[0].cells[i].text = h
        table.rows[0].cells[i].paragraphs[0].runs[0].bold = True
    
    sysuser_data = [
        ('id', '√', 'int', '11', '×', '管理员编号'),
        ('username', '', 'varchar', '20', '×', '用户名'),
        ('telephone', '', 'varchar', '13', '×', '手机号'),
        ('mail', '', 'varchar', '20', '×', '邮箱'),
        ('password', '', 'varchar', '40', '×', '密码'),
        ('dept_id', '', 'int', '11', '×', '部门id'),
        ('status', '', 'int', '11', '×', '1正常 0冻结 2删除'),
        ('remark', '', 'varchar', '200', '√', '备注'),
        ('operator', '', 'varchar', '20', '×', '操作者'),
        ('operate_time', '', 'datetime', '', '×', '操作时间'),
        ('operate_ip', '', 'varchar', '20', '×', '操作IP'),
    ]
    for data in sysuser_data:
        row = table.add_row()
        for i, val in enumerate(data):
            row.cells[i].text = val
    
    doc.add_paragraph()
    
    # 10. 订单表
    doc.add_paragraph('10. 订单表（train_order）')
    p = doc.add_paragraph()
    p.add_run('订单表用于存储订单主信息，是订单业务的核心表。该表存储在独立的订单库t_train_order中。')
    
    table = doc.add_table(rows=1, cols=6)
    table.style = 'Table Grid'
    for i, h in enumerate(headers):
        table.rows[0].cells[i].text = h
        table.rows[0].cells[i].paragraphs[0].runs[0].bold = True
    
    order_data = [
        ('id', '√', 'bigint', '21', '×', '订单编号'),
        ('order_id', '', 'varchar', '40', '×', '订单号'),
        ('ticket', '', 'varchar', '60', '×', '日期'),
        ('user_id', '', 'bigint', '20', '×', '用户ID'),
        ('train_number_id', '', 'int', '11', '×', '车次ID'),
        ('from_station_id', '', 'int', '11', '×', '出发站'),
        ('to_station_id', '', 'int', '11', '×', '到达站'),
        ('train_start', '', 'datetime', '', '×', '发车时间'),
        ('train_end', '', 'datetime', '', '×', '到达时间'),
        ('total_money', '', 'int', '11', '×', '总金额'),
        ('status', '', 'int', '11', '×', '10待支付 20已支付 30超时取消 40已退款'),
        ('refund_status', '', 'int', '11', '×', '10提交 20审核 30退款中 40成功 50失败'),
        ('create_time', '', 'datetime', '', '×', '创建时间'),
        ('expire_time', '', 'datetime', '', '×', '最晚支付时间'),
        ('update_time', '', 'datetime', '', '×', '更新时间'),
    ]
    for data in order_data:
        row = table.add_row()
        for i, val in enumerate(data):
            row.cells[i].text = val
    
    doc.add_paragraph()
    
    # 11. 订单明细表
    doc.add_paragraph('11. 订单明细表（train_order_detail）')
    p = doc.add_paragraph()
    p.add_run('订单明细表用于存储订单的明细信息，每个乘车人对应一条明细记录，包含具体的座位信息。该表与订单表同属订单库t_train_order。')
    
    table = doc.add_table(rows=1, cols=6)
    table.style = 'Table Grid'
    for i, h in enumerate(headers):
        table.rows[0].cells[i].text = h
        table.rows[0].cells[i].paragraphs[0].runs[0].bold = True
    
    orderdetail_data = [
        ('id', '√', 'bigint', '21', '×', '明细编号'),
        ('order_id', '', 'varchar', '40', '×', '子订单号'),
        ('parent_order_id', '', 'varchar', '40', '×', '主订单号'),
        ('ticket', '', 'varchar', '60', '×', '日期'),
        ('user_id', '', 'bigint', '20', '×', '用户ID'),
        ('traveller_id', '', 'bigint', '20', '×', '乘客ID'),
        ('train_number_id', '', 'int', '11', '×', '车次ID'),
        ('from_station_id', '', 'int', '11', '×', '出发站'),
        ('to_station_id', '', 'int', '11', '×', '到达站'),
        ('carriage_number', '', 'int', '11', '×', '车厢号'),
        ('row_number', '', 'int', '11', '×', '排号'),
        ('seat_number', '', 'int', '11', '×', '座位号'),
        ('seat_level', '', 'int', '11', '×', '0特等 1一等 2二等 3无座'),
        ('train_start', '', 'datetime', '', '×', '发车时间'),
        ('train_end', '', 'datetime', '', '×', '到达时间'),
        ('money', '', 'int', '11', '×', '票价'),
        ('show_number', '', 'varchar', '20', '×', '展示编号'),
        ('status', '', 'int', '11', '×', '10待支付 20已支付 30超时取消'),
        ('create_time', '', 'datetime', '', '×', '创建时间'),
        ('expire_time', '', 'datetime', '', '×', '过期时间'),
        ('update_time', '', 'datetime', '', '×', '更新时间'),
    ]
    for data in orderdetail_data:
        row = table.add_row()
        for i, val in enumerate(data):
            row.cells[i].text = val
    
    doc.add_paragraph()
    
    # 12. 座位表
    doc.add_paragraph('12. 座位表（train_seat）')
    p = doc.add_paragraph()
    p.add_run('座位表用于存储座位库存信息，是系统中数据量最大的表。该表采用分库分表策略，按车次ID取模分布在db_seat_1至db_seat_5共5个数据库中，实现水平扩展。')
    
    table = doc.add_table(rows=1, cols=6)
    table.style = 'Table Grid'
    for i, h in enumerate(headers):
        table.rows[0].cells[i].text = h
        table.rows[0].cells[i].paragraphs[0].runs[0].bold = True
    
    seat_data = [
        ('id', '√', 'bigint', '21', '×', '座位编号'),
        ('ticket', '', 'varchar', '60', '×', '日期 yyyy-MM-dd'),
        ('user_id', '', 'bigint', '20', '×', '用户ID'),
        ('traveller_id', '', 'bigint', '20', '×', '乘客ID'),
        ('train_number_id', '', 'int', '11', '×', '车次ID'),
        ('carriage_number', '', 'int', '11', '×', '车厢号'),
        ('row_number', '', 'int', '11', '×', '排号'),
        ('seat_number', '', 'int', '11', '×', '座位号'),
        ('seat_level', '', 'int', '11', '×', '0特等 1一等 2二等 3无座'),
        ('train_start', '', 'datetime', '', '×', '发车时间'),
        ('train_end', '', 'datetime', '', '×', '到达时间'),
        ('money', '', 'int', '11', '×', '票价'),
        ('show_number', '', 'varchar', '20', '×', '展示编号'),
        ('status', '', 'int', '11', '×', '0初始 1已放票 2锁定 3已售 4不外放'),
        ('from_station_id', '', 'int', '11', '×', '出发站'),
        ('to_station_id', '', 'int', '11', '×', '到达站'),
    ]
    for data in seat_data:
        row = table.add_row()
        for i, val in enumerate(data):
            row.cells[i].text = val
    
    doc.add_paragraph()
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('数据库设计遵循第三范式（3NF），有效减少了数据冗余，保证了数据一致性。同时，为了提升查询性能，系统在高频查询字段上建立了丰富的索引，主要包括：')
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('（1）唯一索引：车次表的车次号、用户表的用户名/手机号/邮箱、订单表的订单号等字段建立了唯一索引，保证了数据的唯一性，同时也提升了按这些字段查询的性能。')
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('（2）普通索引：车站表的车站名称和城市ID、用户-乘车人关联表的用户ID、订单表的车次ID+日期、订单表的用户ID、订单表的过期时间、订单明细表的主订单号、座位表的车次ID+日期等字段建立了普通索引，有效提升了这些高频查询场景的性能。')
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('（3）联合索引：对于多条件组合查询的场景，建立了联合索引，如订单表的（车次ID，日期）联合索引、座位表的（车次ID，日期）联合索引等，遵循最左前缀原则，大幅提升了多条件查询的效率。')
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('通过合理的索引设计，在保证数据一致性的同时，有效提升了系统的查询性能，满足了高并发场景下的查询需求。')
    
    doc.add_heading('2.7 本章小结', level=2)
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('本章主要介绍了12306火车票预订管理系统的总体设计。首先阐述了系统的总体功能架构，将系统分为用户端和管理端两大部分；然后分别对前台操作功能（注册登录、车次查询、订单管理、乘车人管理）和后台管理功能（用户管理、车次管理、订单管理、数据分析）进行了详细设计；接着介绍了系统的核心技术架构，包括分库分表、缓存、搜索、消息队列等技术的应用；最后重点介绍了数据库设计，包括概念设计（E-R图）和逻辑设计（12张数据表的详细结构），并说明了分库分表策略和索引设计原则，为后续系统实现奠定了数据基础。')
    
    doc.add_page_break()
    
    # ==================== 第3章 系统实现 ====================
    
    doc.add_heading('3 12306火车票预订系统实现', level=1)
    
    doc.add_heading('3.1 系统实现环境', level=2)
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('12306火车票预订管理系统的开发与运行环境如下表所示：')
    
    table = doc.add_table(rows=1, cols=2)
    table.style = 'Table Grid'
    table.rows[0].cells[0].text = '名称'
    table.rows[0].cells[1].text = '环境'
    table.rows[0].cells[0].paragraphs[0].runs[0].bold = True
    table.rows[0].cells[1].paragraphs[0].runs[0].bold = True
    
    env_data = [
        ('操作系统', 'Windows 11'),
        ('处理器', 'Intel Core i7'),
        ('内存', '16GB'),
        ('开发工具', 'IntelliJ IDEA 2023'),
        ('JDK版本', 'JDK 17'),
        ('后端框架', 'Spring Boot 2.7.18'),
        ('ORM框架', 'MyBatis'),
        ('分库分表', 'Sharding-JDBC'),
        ('前端技术', 'Vue 3 + JSP + ECharts'),
        ('数据库', 'MySQL 8.0'),
        ('缓存', 'Redis 6.0'),
        ('搜索引擎', 'Elasticsearch 6.2.4'),
        ('消息队列', 'RabbitMQ 3.8'),
        ('数据同步', 'Canal'),
        ('Web服务器', 'Tomcat 9.0'),
    ]
    for data in env_data:
        row = table.add_row()
        row.cells[0].text = data[0]
        row.cells[1].text = data[1]
    
    doc.add_heading('3.2 前台操作功能实现', level=2)
    
    doc.add_heading('3.2.1 注册登录实现', level=2)
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('用户注册功能通过UserController的register方法实现。用户提交注册信息后，系统首先校验用户名是否已存在，如果已存在则返回失败提示；校验通过后使用BCrypt算法对密码进行哈希加密，然后将用户信息存入数据库。BCrypt算法是一种安全的密码哈希算法，它会自动生成盐值并进行多次哈希，有效防止彩虹表攻击。')
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('用户登录功能通过UserController的login方法实现。用户输入手机号和密码后，系统根据手机号查询用户信息，然后使用BCryptPasswordEncoder的matches方法验证密码是否正确。验证通过后，将用户信息存入HttpSession中，并生成CSRF Token存入Session，用于后续请求的安全校验。登录拦截器LoginFilter会对需要登录的请求进行拦截，检查Session中是否存在用户信息，如果不存在则返回未登录错误。')
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('核心实现代码如下：')
    
    # 代码示例
    p = doc.add_paragraph()
    run = p.add_run('@RestController\n@RequestMapping("/user")\npublic class UserController {\n    @Autowired\n    private UserService userService;\n    \n    @PostMapping("/register")\n    public Result register(@RequestBody User user) {\n        boolean isExist = userService.checkUsernameExist(user.getName());\n        if (isExist) {\n            return Result.fail("用户名已存在");\n        }\n        userService.register(user);\n        return Result.success();\n    }\n    \n    @PostMapping("/login")\n    public Result login(@RequestBody User user, HttpSession session) {\n        User loginUser = userService.login(user);\n        if (loginUser != null) {\n            session.setAttribute("user", loginUser);\n            String csrfToken = UUID.randomUUID().toString();\n            session.setAttribute("csrfToken", csrfToken);\n            return Result.success(loginUser);\n        }\n        return Result.fail("用户名或密码错误");\n    }\n}')
    run.font.name = 'Consolas'
    run.font.size = Pt(10)
    
    doc.add_heading('3.2.2 车次查询实现', level=2)
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('车次查询功能采用多级缓存架构来提升查询性能。用户选择出发站、到达站和日期后，系统首先查询Elasticsearch获取符合条件的车次列表；然后批量从Redis中获取这些车次的详情信息和余票数量；对于Redis中没有的车次信息，再回源到MySQL数据库查询，并同步更新到Redis缓存中。')
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('省市区三级联动查询通过三表JOIN实现。系统查询省份、城市、车站三张表的关联数据，然后在Java代码中通过computeIfAbsent方法递归组装为省→市→站的树形结构，返回给前端进行渲染。这种方式减少了前端的多次请求，提升了用户体验。')
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('余票查询是系统的核心功能，也是性能优化的重点。座位数据采用分库分表存储，按车次ID取模分布在5个数据库中。查询余票时，系统根据车次ID路由到对应的分库，统计各座位等级的可用座位数量。为了进一步提升查询性能，系统还将余票数量缓存在Redis中，通过Canal订阅MySQL的binlog实现缓存的实时更新。')
    
    doc.add_heading('3.2.3 订单实现', level=2)
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('订单创建是系统最核心的业务流程，涉及座位锁定、订单生成、消息发送等多个步骤，需要保证数据的一致性。下单流程如下：')
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('1. 校验用户登录状态和乘车人信息；')
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('2. 根据车次ID路由到对应的座位分库，查询可用座位；')
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('3. 使用数据库事务锁定座位（更新座位状态为"锁定"）；')
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('4. 在订单库中创建订单主记录和订单明细记录；')
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('5. 发送延时消息到RabbitMQ，设置30分钟TTL；')
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('6. 返回订单号给前端。')
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('订单超时取消通过RabbitMQ的死信队列实现。订单创建时发送的延时消息在30分钟后会进入死信队列，消费者接收到死信消息后，检查订单状态，如果仍为"待支付"状态，则自动取消订单，将订单状态更新为"超时取消"，并释放对应的座位（将座位状态改回"已放票"）。这种异步处理方式避免了定时任务轮询带来的性能损耗，保证了超时处理的准确性。')
    
    doc.add_heading('3.2.4 乘车人管理实现', level=2)
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('乘车人管理功能允许用户添加、查看、删除乘车人信息。用户添加乘车人时需要填写姓名、证件类型、证件号码、联系方式等信息，系统会对证件号码等信息进行格式校验。为了保护用户隐私，在展示乘车人列表时，证件号码会进行脱敏处理，只显示前3位和后3位，中间用星号代替。')
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('用户与乘车人是多对多关系，通过train_user_traveller关联表实现。一个用户可以添加多个乘车人，下单时可以选择多个乘车人批量购票。查询用户的乘车人列表时，通过关联表JOIN查询乘车人详细信息，保证数据的一致性。')
    
    doc.add_heading('3.3 后台管理模块实现', level=2)
    
    doc.add_heading('3.3.1 用户管理实现', level=2)
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('后台用户管理功能允许管理员查看和管理系统中的所有用户。管理员可以查看用户列表，支持分页查询和按用户名、手机号搜索；可以启用或禁用用户账号，禁用后的用户无法登录系统；可以查看用户的详细信息，包括注册时间、最后登录时间等。')
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('后台登录通过AdminLoginFilter进行拦截校验。管理员登录后，系统会验证用户的角色权限，只有具有管理员角色的用户才能访问后台管理页面。所有后台操作都会记录操作日志，包括操作人、操作时间、操作内容、操作IP等信息，便于后续审计。')
    
    doc.add_heading('3.3.2 车次管理实现', level=2)
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('车次管理功能提供了车次信息的完整CRUD操作。管理员可以添加新的车次，设置车次号、始发站、终点站、车型、列车类型、座位总数等信息；可以编辑已有的车次信息；可以删除不再运营的车次；还可以查看车次的经停站详情，管理每个经停站的站序、到站时间、票价等信息。')
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('座位生成与发布是车次管理的重要功能。系统可以根据车次的座位配置自动生成指定日期的座位数据，包括车厢号、排号、座位号、座位等级等。生成的座位初始状态为"初始"，管理员可以执行"放票"操作，将座位状态更新为"已放票"，这样用户就可以查询和预订这些座位了。座位生成使用Python脚本批量生成，提高了数据生成的效率。')
    
    doc.add_heading('3.3.3 订单管理实现', level=2)
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('后台订单管理功能允许管理员查看和管理系统中的所有订单。管理员可以查看订单列表，支持按订单号、用户手机号、日期范围、订单状态等条件进行筛选查询；可以查看订单的详细信息，包括每个乘车人的姓名、证件号、座位信息等；可以处理用户的退款申请，执行退款操作。')
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('退款流程需要保证数据一致性：首先验证订单状态是否符合退款条件，然后将订单状态更新为"退款中"，接着执行退款操作（模拟），退款成功后将订单状态更新为"已退款"，最后释放对应的座位。整个退款过程使用数据库事务保证原子性，任何一步失败都会回滚，保证数据的一致性。')
    
    doc.add_heading('3.3.4 数据分析实现', level=2)
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('数据分析仪表盘使用ECharts图表库实现数据可视化。系统提供了多种统计图表，帮助管理员直观地了解系统运营情况：')
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('（1）今日概览：统计今日订单数、今日销售额、今日新增用户数、今日发车次等核心指标，以卡片形式展示在仪表盘顶部。')
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('（2）小时订单趋势：使用柱状图展示当日每个小时的订单数量变化，帮助管理员了解订单高峰时段。')
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('（3）订单状态分布：使用饼图展示不同状态订单的占比，包括待支付、已支付、已取消、已退款等。')
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('（4）热门车站排行：使用柱状图展示订单量最多的前10个车站，帮助管理员了解热门线路。')
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('（5）全国客流热力图：在地图上展示各省份的订单量分布，颜色越深表示订单量越大，直观展示全国客流分布情况。')
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('所有统计数据都通过AnalyticsMapper从数据库中查询，使用SQL聚合函数进行统计计算，然后通过RESTful API返回给前端，前端使用ECharts进行图表渲染。')
    
    doc.add_heading('3.5 本章小结', level=2)
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('本章介绍了12306火车票预订管理系统的具体实现。首先说明了系统的开发与运行环境；然后详细介绍了前台各功能模块的实现，包括注册登录、车次查询、订单管理、乘车人管理等；接着介绍了后台管理各模块的实现，包括用户管理、车次管理、订单管理、数据分析等；最后展示了部分核心代码和实现界面。通过Spring Boot、MyBatis、Redis、Elasticsearch、RabbitMQ等技术的综合应用，实现了一个功能完整、性能优良的火车票预订管理系统。')
    
    doc.add_page_break()
    
    # ==================== 第4章 系统测试 ====================
    
    doc.add_heading('4 12306火车票预订系统的测试', level=1)
    
    doc.add_heading('4.1 测试目标', level=2)
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('系统测试是软件开发过程中的重要环节，旨在发现软件中的错误和缺陷，从而帮助开发人员及时修复问题，提高软件质量和可靠性。本系统测试的主要目标包括：')
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('1. 功能正确性：验证系统的各项功能是否按照需求规格说明书的要求正常工作，确保用户注册登录、车次查询、订单管理、后台管理等核心功能都能正确执行。')
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('2. 数据一致性：验证数据库操作的正确性，确保增删改查操作能够正确执行，数据在各个模块之间保持一致性，特别是订单创建、座位锁定、退款等涉及多表操作的场景。')
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('3. 安全性验证：验证系统的安全机制是否有效，包括密码加密存储、登录认证、CSRF防护、权限控制等，确保系统能够抵御常见的安全攻击。')
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('4. 用户体验验证：验证系统的界面是否友好，操作是否便捷，响应速度是否满足用户需求，确保用户能够顺利完成各项操作。')
    
    doc.add_heading('4.2 功能测试', level=2)
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('本系统采用黑盒测试方法，对各项功能进行了全面测试。以下是主要功能的测试用例：')
    
    # 1. 注册登录测试
    doc.add_paragraph('1. 注册登录测试：验证用户和管理员是否可以成功进入系统。如下表4-1所示：')
    
    table = doc.add_table(rows=1, cols=4)
    table.style = 'Table Grid'
    table.rows[0].cells[0].text = '用例名称'
    table.rows[0].cells[1].text = '用例描述'
    table.rows[0].cells[2].text = '初始条件'
    table.rows[0].cells[3].text = '测试过程'
    for i in range(4):
        table.rows[0].cells[i].paragraphs[0].runs[0].bold = True
    
    row = table.add_row()
    row.cells[0].text = '注册登录测试'
    row.cells[1].text = '模拟用户注册和登录系统'
    row.cells[2].text = '系统正常运行'
    row.cells[3].text = '1. 用户注册\n2. 用户登录\n3. 错误密码登录\n4. 管理员登录'
    
    # 测试步骤表
    table2 = doc.add_table(rows=1, cols=4)
    table2.style = 'Table Grid'
    headers2 = ['序号', '操作', '输入与说明', '期望结果']
    for i, h in enumerate(headers2):
        table2.rows[0].cells[i].text = h
        table2.rows[0].cells[i].paragraphs[0].runs[0].bold = True
    
    login_test_data = [
        ('1', '用户注册', '输入手机号、密码、昵称，点击注册', '注册成功，数据库中新增用户记录，密码为BCrypt哈希值'),
        ('2', '用户登录', '输入已注册的手机号和正确密码，点击登录', '登录成功，跳转到首页，顶栏显示用户昵称'),
        ('3', '错误密码登录', '输入正确手机号和错误密码，点击登录', '登录失败，提示"用户名或密码错误"'),
        ('4', '管理员登录', '输入管理员账号和密码，点击登录', '登录成功，进入后台管理页面'),
    ]
    for data in login_test_data:
        row = table2.add_row()
        for i, val in enumerate(data):
            row.cells[i].text = val
    
    doc.add_paragraph()
    
    # 2. 车次查询测试
    doc.add_paragraph('2. 车次查询测试：测试用户是否可以成功查询车次信息和余票情况。如下表4-2所示：')
    
    table = doc.add_table(rows=1, cols=4)
    table.style = 'Table Grid'
    table.rows[0].cells[0].text = '用例名称'
    table.rows[0].cells[1].text = '用例描述'
    table.rows[0].cells[2].text = '初始条件'
    table.rows[0].cells[3].text = '测试过程'
    for i in range(4):
        table.rows[0].cells[i].paragraphs[0].runs[0].bold = True
    
    row = table.add_row()
    row.cells[0].text = '车次查询测试'
    row.cells[1].text = '用户查询车次和余票信息'
    row.cells[2].text = '用户已登录，数据库中有车次和座位数据'
    row.cells[3].text = '1. 选择出发站\n2. 选择到达站\n3. 选择日期\n4. 点击查询'
    
    table2 = doc.add_table(rows=1, cols=4)
    table2.style = 'Table Grid'
    for i, h in enumerate(headers2):
        table2.rows[0].cells[i].text = h
        table2.rows[0].cells[i].paragraphs[0].runs[0].bold = True
    
    query_test_data = [
        ('1', '省市区三级联动', '选择省份，查看城市列表；选择城市，查看车站列表', '城市列表随省份变化，车站列表随城市变化，数据正确'),
        ('2', '车次查询', '选择出发站、到达站、日期，点击查询', '表格展示符合条件的车次列表，包含车次号、车型、时间、余票数等信息'),
        ('3', '余票显示', '查看查询结果中的余票数量', '各座位等级的余票数量显示正确，与数据库中数据一致'),
        ('4', '无结果查询', '选择没有直达车次的两个车站', '显示"暂无符合条件的车次"提示'),
    ]
    for data in query_test_data:
        row = table2.add_row()
        for i, val in enumerate(data):
            row.cells[i].text = val
    
    doc.add_paragraph()
    
    # 3. 订单测试
    doc.add_paragraph('3. 订单测试：测试用户是否可以成功下单、支付、取消订单。如下表4-3所示：')
    
    table = doc.add_table(rows=1, cols=4)
    table.style = 'Table Grid'
    table.rows[0].cells[0].text = '用例名称'
    table.rows[0].cells[1].text = '用例描述'
    table.rows[0].cells[2].text = '初始条件'
    table.rows[0].cells[3].text = '测试过程'
    for i in range(4):
        table.rows[0].cells[i].paragraphs[0].runs[0].bold = True
    
    row = table.add_row()
    row.cells[0].text = '订单测试'
    row.cells[1].text = '用户下单、支付、取消订单'
    row.cells[2].text = '用户已登录，已添加乘车人，车次有可用座位'
    row.cells[3].text = '1. 选择车次\n2. 选择乘车人\n3. 确认下单\n4. 支付订单'
    
    table2 = doc.add_table(rows=1, cols=4)
    table2.style = 'Table Grid'
    for i, h in enumerate(headers2):
        table2.rows[0].cells[i].text = h
        table2.rows[0].cells[i].paragraphs[0].runs[0].bold = True
    
    order_test_data = [
        ('1', '创建订单', '选择车次和乘车人，点击确认下单', '订单创建成功，返回订单号，座位状态变为"锁定"，订单状态为"待支付"'),
        ('2', '订单列表', '进入"我的订单"页面', '显示用户的所有订单，包含订单号、车次、日期、金额、状态等信息'),
        ('3', '订单详情', '点击某个订单查看详情', '显示订单详细信息，包含乘车人信息、座位信息、票价明细等'),
        ('4', '支付订单', '点击"立即支付"按钮', '订单状态变为"已支付"，座位状态变为"已售"'),
        ('5', '取消订单', '对待支付订单点击"取消订单"', '订单状态变为"已取消"，座位被释放，状态变回"已放票"'),
    ]
    for data in order_test_data:
        row = table2.add_row()
        for i, val in enumerate(data):
            row.cells[i].text = val
    
    doc.add_paragraph()
    
    # 4. 乘车人管理测试
    doc.add_paragraph('4. 乘车人管理测试：测试用户是否可以成功添加和管理乘车人信息。如下表4-4所示：')
    
    table = doc.add_table(rows=1, cols=4)
    table.style = 'Table Grid'
    table.rows[0].cells[0].text = '用例名称'
    table.rows[0].cells[1].text = '用例描述'
    table.rows[0].cells[2].text = '初始条件'
    table.rows[0].cells[3].text = '测试过程'
    for i in range(4):
        table.rows[0].cells[i].paragraphs[0].runs[0].bold = True
    
    row = table.add_row()
    row.cells[0].text = '乘车人管理测试'
    row.cells[1].text = '用户添加和管理乘车人'
    row.cells[2].text = '用户已登录'
    row.cells[3].text = '1. 添加乘车人\n2. 查看乘车人列表\n3. 删除乘车人'
    
    table2 = doc.add_table(rows=1, cols=4)
    table2.style = 'Table Grid'
    for i, h in enumerate(headers2):
        table2.rows[0].cells[i].text = h
        table2.rows[0].cells[i].paragraphs[0].runs[0].bold = True
    
    traveller_test_data = [
        ('1', '添加乘车人', '填写乘车人姓名、身份证号、联系方式，点击保存', '乘车人添加成功，数据库中新增乘车人记录和关联记录'),
        ('2', '乘车人列表', '进入"乘车人管理"页面', '显示用户添加的所有乘车人，身份证号脱敏显示'),
        ('3', '删除乘车人', '点击某个乘车人的删除按钮', '乘车人被删除，关联记录也被删除'),
        ('4', '选择乘车人', '下单时选择多个乘车人', '可以选择多个乘车人批量购票，每个乘车人对应一张车票'),
    ]
    for data in traveller_test_data:
        row = table2.add_row()
        for i, val in enumerate(data):
            row.cells[i].text = val
    
    doc.add_paragraph()
    
    # 5. 后台管理测试
    doc.add_paragraph('5. 后台管理测试：验证管理员是否可以正常使用后台管理功能。如下表4-5所示：')
    
    table = doc.add_table(rows=1, cols=4)
    table.style = 'Table Grid'
    table.rows[0].cells[0].text = '用例名称'
    table.rows[0].cells[1].text = '用例描述'
    table.rows[0].cells[2].text = '初始条件'
    table.rows[0].cells[3].text = '测试过程'
    for i in range(4):
        table.rows[0].cells[i].paragraphs[0].runs[0].bold = True
    
    row = table.add_row()
    row.cells[0].text = '后台管理测试'
    row.cells[1].text = '管理员使用后台管理功能'
    row.cells[2].text = '管理员已登录'
    row.cells[3].text = '1. 用户管理\n2. 车次管理\n3. 订单管理\n4. 数据分析'
    
    table2 = doc.add_table(rows=1, cols=4)
    table2.style = 'Table Grid'
    for i, h in enumerate(headers2):
        table2.rows[0].cells[i].text = h
        table2.rows[0].cells[i].paragraphs[0].runs[0].bold = True
    
    admin_test_data = [
        ('1', '用户管理', '进入用户管理页面，搜索用户，禁用/启用用户', '可以查看用户列表，支持搜索，禁用后用户无法登录'),
        ('2', '车次管理', '进入车次管理页面，添加/编辑/删除车次', '可以管理车次信息，数据正确保存到数据库'),
        ('3', '订单管理', '进入订单管理页面，查看订单，处理退款', '可以查看所有订单，支持多条件筛选，退款流程正常'),
        ('4', '数据分析', '进入数据分析仪表盘', '各种图表正常渲染，数据统计准确'),
        ('5', '未登录拦截', '未登录直接访问后台页面', '跳转到登录页面，提示"请先登录"'),
    ]
    for data in admin_test_data:
        row = table2.add_row()
        for i, val in enumerate(data):
            row.cells[i].text = val
    
    doc.add_paragraph()
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('通过对系统各项功能的全面测试，所有测试用例均通过，系统功能运行正常，数据一致性良好，安全机制有效，用户体验良好，达到了预期的设计目标。')
    
    doc.add_heading('4.3 本章小结', level=2)
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('本章介绍了12306火车票预订管理系统的测试工作。首先说明了系统测试的目标，包括功能正确性、数据一致性、安全性验证和用户体验验证；然后详细介绍了功能测试的内容，包括注册登录测试、车次查询测试、订单测试、乘车人管理测试和后台管理测试，列出了详细的测试用例和预期结果；最后对测试结果进行了总结，所有测试用例均通过，系统功能正常，满足设计要求。')
    
    doc.add_page_break()
    
    # ==================== 第5章 结论与展望 ====================
    
    doc.add_heading('5 结论与展望', level=1)
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('随着中国铁路事业的快速发展和互联网技术的不断进步，火车票预订已成为人们日常出行的重要环节。12306作为全国统一的铁路票务平台，面临着高并发、大数据量、强一致性等技术挑战。本研究以12306为蓝本，设计并实现了一个基于Spring Boot的火车票预订管理系统，旨在探索高并发票务系统的数据库设计与实现方案。')
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('本系统的主要工作和贡献如下：')
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('第一，完成了系统的需求分析和总体设计。通过对铁路票务业务的深入分析，明确了系统的功能需求和非功能需求，设计了用户端和管理端两大功能模块，涵盖了从车次查询、余票预订到后台管理的完整业务流程。')
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('第二，设计了合理的数据库架构。采用分库分表策略，将系统数据分布在7个数据库中，其中座位数据按车次ID水平分片到5个数据库，有效提升了系统的并发处理能力和数据容量。共设计了12张数据表，涵盖省份、城市、车站、车次、用户、乘车人、订单、座位等核心业务实体，通过主键、外键、唯一约束等保证数据的完整性和一致性。')
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('第三，应用了多种性能优化技术。通过Redis缓存、Elasticsearch全文检索、RabbitMQ消息队列、Canal数据同步等技术的综合应用，构建了高性能的系统架构，有效应对了高并发场景下的查询和预订压力。')
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('第四，实现了完整的系统功能。基于Spring Boot和MyBatis框架，实现了用户注册登录、车次查询、在线预订、订单管理、乘车人管理等用户端功能，以及用户管理、车次管理、订单管理、数据分析等管理端功能，系统功能完整，运行稳定。')
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('第五，注重系统安全性设计。采用BCrypt密码加密、CSRF防护、登录认证、权限控制等多种安全措施，保障了系统的数据安全和用户隐私。')
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('通过本次数据库设计实训，完整实践了从需求分析、概念设计、逻辑设计到物理实现的数据库设计全流程，深入理解了关系数据库设计的核心原则和方法，掌握了分库分表、索引优化、缓存设计等高级数据库技术，提升了数据库设计和优化的实践能力。')
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('同时，系统也存在一些不足之处，需要在后续工作中进一步改进和完善：')
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('第一，分布式事务处理。本系统涉及跨库操作（如订单创建需要同时操作座位分库和订单库），目前通过应用层保证最终一致性，后续可以引入Seata等分布式事务框架，实现更强的数据一致性保证。')
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('第二，读写分离。目前数据库采用单库读写模式，在高并发场景下可能出现读性能瓶颈。后续可以实现MySQL主从复制，进行读写分离，进一步提升系统的读性能。')
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('第三，监控与告警。目前系统缺乏完善的监控机制，后续可以引入Prometheus + Grafana搭建监控体系，对系统的关键指标（如QPS、响应时间、错误率）进行实时监控，并设置告警规则，及时发现和处理系统异常。')
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('第四，压力测试与性能调优。可以使用JMeter等工具对系统进行压力测试，模拟高并发场景，找出系统的性能瓶颈，进行针对性的优化，进一步提升系统的并发处理能力。')
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('第五，功能完善。可以进一步完善系统功能，增加改签、换乘、选座等高级功能，提升用户体验；增加更多的数据分析维度，为运营决策提供更全面的数据支持。')
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('总之，通过本次数据库设计实训，不仅完成了一个功能完整的火车票预订管理系统，更重要的是深入理解了数据库设计的核心思想和方法，掌握了高并发场景下的数据库优化技术，为今后从事数据库相关工作打下了坚实的基础。')
    
    doc.add_page_break()
    
    # ==================== 参考文献 ====================
    
    p = doc.add_heading('参考文献', level=1)
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    
    references = [
        '[1] 萨师煊, 王珊. 数据库系统概论[M]. 北京: 高等教育出版社, 2014.',
        '[2] 姜承尧. MySQL技术内幕：InnoDB存储引擎[M]. 北京: 机械工业出版社, 2013.',
        '[3] 李海翔. 数据库查询优化器的艺术：原理解析与SQL性能优化[M]. 北京: 机械工业出版社, 2014.',
        '[4] 张甦, 王珊. 数据库系统实现[M]. 北京: 机械工业出版社, 2010.',
        '[5] 陈畅亮. 分布式数据库架构及企业实践：基于Mycat中间件[M]. 北京: 电子工业出版社, 2016.',
        '[6] 王涛. ShardingSphere实战：分库分表+读写分离+分布式事务[M]. 北京: 电子工业出版社, 2021.',
        '[7] 周志明. 深入理解Java虚拟机：JVM高级特性与最佳实践[M]. 北京: 机械工业出版社, 2019.',
        '[8] 方腾飞, 魏鹏, 程晓明. Java并发编程的艺术[M]. 北京: 机械工业出版社, 2015.',
        '[9] 王磊. Spring Boot实战[M]. 北京: 人民邮电出版社, 2016.',
        '[10] 刘增辉. MyBatis从入门到精通[M]. 北京: 电子工业出版社, 2016.',
        '[11] 黄健宏. Redis设计与实现[M]. 北京: 机械工业出版社, 2014.',
        '[12] 朱忠华. RabbitMQ实战指南[M]. 北京: 电子工业出版社, 2017.',
        '[13] 秦金卫. Elasticsearch实战[M]. 北京: 人民邮电出版社, 2018.',
        '[14] 阿里巴巴. 阿里巴巴Java开发手册[M]. 北京: 电子工业出版社, 2018.',
        '[15] Fowler M, Sadalage P J. 数据库重构[M]. 北京: 机械工业出版社, 2013.',
    ]
    
    for ref in references:
        p = doc.add_paragraph(ref)
        p.paragraph_format.first_line_indent = Pt(0)
        p.paragraph_format.left_indent = Pt(24)
        p.paragraph_format.hanging_indent = Pt(24)
    
    doc.add_page_break()
    
    # ==================== 致谢 ====================
    
    p = doc.add_heading('致  谢', level=1)
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('“饮其流时思其源，成吾学时念吾师”，首先我要感谢数据库设计实训课程的老师。老师以渊博的专业知识，严谨的治学态度，精益求精的工作风格，诲人不倦的高尚师德，朴实无华、平易近人的人格魅力对我影响深远。在课程学习过程中，老师不仅传授了数据库设计的理论知识，还引导我们进行实践探索，帮助我们解决遇到的各种问题。从需求分析到概念设计，从逻辑设计到物理实现，每一个环节都离不开老师的悉心指导。老师的教诲不仅让我掌握了数据库设计的核心技术，更让我学会了严谨的治学态度和科学的思维方法，赋予我终生受益无穷之道。')
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('其次，我要感谢我的同学们。在课程设计过程中，我们一起讨论问题，分享经验，互相帮助，共同进步。每当遇到技术难题时，同学们总会热情地伸出援手，帮我排忧解难。在与同学们的交流中，我不仅学到了很多知识和技巧，更感受到了团队合作的力量。“山河不足重，重在遇知己”，感谢同学们在学习和生活中给予我的帮助和支持，这段共同奋斗的时光将成为我大学记忆中宝贵的财富。')
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('最后，我要感谢我的家人。感谢父母一直以来对我的支持和鼓励，是你们的理解和包容让我能够专心学业，不断进步。你们的关爱是我前进的动力，也是我最坚强的后盾。')
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('行文终有收笔时，感恩所有经历，感恩所有祝愿。展望未来，我将继续努力学习，不断提升自己的专业能力，以梦为马，不负韶华，用所学知识回报社会，不辜负老师和家人的期望。')
    
    doc.add_page_break()
    
    # ==================== 附录 ====================
    
    p = doc.add_heading('附录', level=1)
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    
    doc.add_heading('F1 代码', level=2)
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('本系统的核心代码主要包括实体类、Mapper接口、Service层、Controller层等部分。由于篇幅限制，这里仅列出部分核心代码示例。')
    
    p = doc.add_paragraph()
    p.add_run('（1）用户实体类（User.java）：')
    
    p = doc.add_paragraph()
    run = p.add_run('public class TrainUser {\n    private Long id;\n    private String name;\n    private String password;\n    private String telephone;\n    private String mail;\n    private Integer status;\n    // getter和setter方法省略\n}')
    run.font.name = 'Consolas'
    run.font.size = Pt(10)
    
    p = doc.add_paragraph()
    p.add_run('（2）订单创建核心逻辑：')
    
    p = doc.add_paragraph()
    run = p.add_run('@Transactional\npublic OrderResult createOrder(OrderRequest request) {\n    // 1. 校验用户和乘车人\n    validateUserAndTravellers(request);\n    \n    // 2. 锁定座位\n    List<TrainSeat> seats = seatService.lockSeats(\n        request.getTrainNumberId(),\n        request.getFromStationId(),\n        request.getToStationId(),\n        request.getSeatLevel(),\n        request.getTravellerIds().size()\n    );\n    \n    // 3. 创建订单\n    String orderId = generateOrderId();\n    TrainOrder order = buildOrder(request, orderId, seats);\n    orderMapper.insert(order);\n    \n    // 4. 创建订单明细\n    List<TrainOrderDetail> details = buildOrderDetails(request, orderId, seats);\n    orderDetailMapper.batchInsert(details);\n    \n    // 5. 发送超时取消消息\n    rabbitTemplate.convertAndSend("order.exchange", "order.delay", orderId, \n        message -> {\n            message.getMessageProperties().setExpiration("1800000"); // 30分钟\n            return message;\n        });\n    \n    return new OrderResult(orderId, order.getTotalMoney());\n}')
    run.font.name = 'Consolas'
    run.font.size = Pt(10)
    
    doc.add_heading('F2 文件结构与说明', level=2)
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('本项目采用Maven多模块架构，项目文件结构如下：')
    
    p = doc.add_paragraph()
    run = p.add_run('next12306/\n├── common/              # 共享模块\n│   ├── src/main/java/com/next/model/      # 实体类\n│   ├── src/main/resources/mappers/        # Mapper XML\n│   └── src/main/resources/orderMappers/   # 订单库Mapper\n├── frontend/            # 用户端模块（端口8081）\n│   └── src/main/java/com/next/controller/ # 用户端控制器\n├── backend/             # 管理端模块（端口8082）\n│   ├── src/main/java/com/next/controller/ # 管理端控制器\n│   └── src/main/resources/db/             # 数据库脚本\n│       ├── schema.sql     # 建表脚本\n│       ├── data_train_*.sql # 测试数据\n├── sync/                # Canal同步模块\n├── generator/           # 代码生成器\n├── docs/                # 文档目录\n└── pom.xml              # 父POM')
    run.font.name = 'Consolas'
    run.font.size = Pt(10)
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('各模块说明：')
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('• common模块：公共模块，包含实体类、Mapper接口、工具类等，被其他模块依赖。')
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('• frontend模块：用户端模块，面向普通用户，提供车次查询、订票、订单管理等功能，运行在8081端口。')
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('• backend模块：管理端模块，面向管理员，提供数据分析、车次管理、用户管理等功能，运行在8082端口。')
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('• sync模块：数据同步模块，基于Canal实现MySQL到Redis、Elasticsearch的数据同步。')
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('• generator模块：代码生成器，根据数据库表自动生成实体类和Mapper代码。')
    
    doc.add_heading('F3 其他材料', level=2)
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('除了上述内容外，本项目还包含以下辅助材料：')
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('• E-R图：完整的实体关系图，展示各实体之间的关系和属性。')
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('• 数据流图：展示系统数据流转过程的顶层和1层数据流图。')
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('• 运行说明文档：详细的环境搭建和系统运行说明。')
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('• 问题与解决方案：记录开发过程中遇到的问题及解决方案。')
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('• 实验总结与心得：个人的实验总结和学习心得。')
    
    p = doc.add_paragraph()
    p.first_line_indent = Pt(24)
    p.add_run('• 演示脚本：系统功能演示的操作脚本。')
    
    # 保存文档
    output_path = 'C:\\Users\\cbr\\IdeaProjects\\WebProject\\next12306\\数据库设计实训大作业-12306火车票预订管理系统_v2.docx'
    doc.save(output_path)
    print(f'Word文档生成成功！保存路径：{output_path}')

if __name__ == '__main__':
    create_next12306_report()
