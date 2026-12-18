#!/bin/bash
exec watch -n 2 "free -h; ps -eo pid,comm,rss --sort=-rss | head -8"
