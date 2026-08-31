FROM rabbitmq:3.12-management

# 把插件文件拷进 RabbitMQ 的插件目录
COPY rabbitmq_delayed_message_exchange-3.12.0.ez /plugins/

# 离线启用插件（--offline = 服务未运行时也能执行，构建阶段用这个）
RUN rabbitmq-plugins enable --offline rabbitmq_delayed_message_exchange
