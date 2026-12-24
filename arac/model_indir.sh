r=ai/stable-diffusion; d=sha256:2c9a05f0409d23eec5f7267c54b3b59efc214a340df2e8ace360ab621cabd172
for i in 1 2 3 4 5 6 7 8; do
T=$(curl -s "https://auth.docker.io/token?service=registry.docker.io&scope=repository:$r:pull" | python3 -c "import json,sys;print(json.load(sys.stdin)['token'])")
curl -sSL -C - -H "Authorization: Bearer $T" -o model/sdxl.dduf https://registry-1.docker.io/v2/$r/blobs/$d && break; sleep 3; done
echo "$(echo $d|cut -d: -f2)  model/sdxl.dduf" | sha256sum -c
