import sys
import os,socket,subprocess,struct,secrets
from pathlib import Path
with socket.socket() as s:
    s.bind(('127.0.0.1',0))
    s.listen()
    s.settimeout(4)
    a,b=secrets.token_bytes(32),secrets.token_bytes(32)
    p=subprocess.Popen([sys.executable,'-I','-c',Path('assets/terminal/pty.py').read_text()],stdin=subprocess.PIPE,env=dict(os.environ,SHELL='/bin/bash'))
    p.stdin.write(f'{s.getsockname()[1]} {a.hex()} {b.hex()}\n'.encode())
    p.stdin.close()
    c,_=s.accept()
    assert c.recv(32)==a
    c.settimeout(5)
    c.sendall(b+struct.pack('!IHH',0,24,60))
    def send(data): c.sendall(struct.pack('!I',len(data))+data)
    send(b"cd /tmp; export TEST_VAR=abc123\n")
    send(b"echo ok-$TEST_VAR-$PWD; stty size; exit\n")
    out=b''
    while data:=c.recv(8192): out+=data
    assert b'ok-abc123-/tmp' in out and b'24 60' in out, out[-300:]
    assert p.wait(timeout=4)==0
    print('Interactive PTY, session state, resize and exit passed')
