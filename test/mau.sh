# lay mau trong may: gio(ms) id trang-thai server frmrdy
i=0; while [ $i -lt $1 ]; do echo "$(date +%s%3N) $(dumpsys media.audio_flinger | grep -a -E '^ +[0-9]+ +(yes|no) .*/ +10152' | tr -s ' ' | tr '\n' '|')"; i=$((i+1)); done
