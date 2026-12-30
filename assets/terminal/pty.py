import os, sys, pty, socket, select, struct, signal, fcntl, termios
def read(n):
    buf = b''
    while len(buf) < n:
        data = sock.recv(n-len(buf))
        if not data:
            raise EOFError()
        buf += data
    return buf

# Both ends prove possession of independent one-time values before spawning a shell.
port, proof, expected = sys.stdin.readline().strip().split()
sock = socket.create_connection(('127.0.0.1', int(port)), 8)
sock.sendall(bytes.fromhex(proof))
if read(32) != bytes.fromhex(expected):
    sys.exit(1)
sock.settimeout(None)
pid, fd = pty.fork()
if pid == 0:
    sock.close()
    os.environ['TERM'] = 'xterm-256color'
    os.environ.pop('TMUX', None)
    shell = os.environ.get('SHELL') or os.path.join(os.environ['PREFIX'],'bin/bash')
    os.execl(shell, shell, '-l')
try:
    while True:
        ready, _, _ = select.select([fd, sock], [], [])
        if sock in ready:
            size, = struct.unpack('!I', read(4))
            if size == 0:
                rows, cols = struct.unpack('!HH',read(4))
                fcntl.ioctl(fd,termios.TIOCSWINSZ,struct.pack('HHHH',rows,cols,0,0))
            elif size <= 1048576:
                data = read(size)
                while data:
                    data = data[os.write(fd,data):]
            else:
                break
        if fd in ready:
            chunk = os.read(fd,8192)
            if not chunk:
                break
            sock.sendall(chunk)
except (OSError, EOFError):
    pass
finally:
    os.close(fd)
    sock.close()
    try:
        os.kill(pid,signal.SIGHUP)
    except ProcessLookupError:
        pass
