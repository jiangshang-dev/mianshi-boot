FROM registry.cn-hangzhou.aliyuncs.com/dockerhub_mirror/nginx

ENV LANG en_US.UTF-8

COPY default.conf /etc/nginx/conf.d/default.conf
COPY dist/ /var/www/html/
EXPOSE 80 443
