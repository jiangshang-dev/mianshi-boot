8080 已经是容器在听，宿主机上的 Java 不再挡端口。现在的问题是 **RustFS 没有稳定跑起来**。

`docker ps` 里 `rustfs` 的状态是 `Restarting`，容器在反复退出。你接着执行的 `docker exec jeecg-boot-system getent hosts rustfs` 没有任何输出，说明 `jeecg-boot-system` 里解析不到 `rustfs`。上传时的 `UnknownHostException: rustfs` 就是这个原因。

先看它为什么退出：

```bash
docker logs rustfs --tail 80
```

这个镜像默认用用户 `10001` 写数据目录。如果日志里是权限错误，在服务器上执行：

```bash
chown -R 10001:10001 /home/docker/jeecg-plus/rustfs/rustfs-data
docker restart rustfs
docker exec jeecg-boot-system getent hosts rustfs
```

`getent` 打出 IP 之后，再传文件。把 `docker logs rustfs --tail 80` 的内容发过来，我可以对上具体退出原因。

控制台：
http://103.233.254.223:9001/rustfs/console/buckets/?bucket=wanjuan-public
