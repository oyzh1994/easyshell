FROM easyshell/iris:2025.3

COPY password /etc/iris/password
COPY libfaketime.deb /tmp/libfaketime.deb
RUN dpkg-deb -x /tmp/libfaketime.deb /home/irisowner/faketime
