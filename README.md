### RoverControl
Android スマホから、Ros2 Diff Drive Rover の、Srart / Stop を、指示出来る。  

#### 1.開発環境  

  Ubuntu 24.04  
  AndroidStudio Rabit3  

#### 2. Build  

  $ cd ~/AndroidStudioProjects  
  $ git clone https://github.com/tosa-no-onchan/RoverControl.git  

  AndroidStudio を起動して、ダウンロードした、RoverControl をオープンまたは、import します。  
  しばらく、Gradle が環境を整えて、OK になるまで、じっと待ちます。  
  開発者向けオプションを有効にして、USBデバッグを有効にして、Android スマホを、USB で接続します。
  AndroidStudio の デバイスに、繋げた スマホのデバイスが、選ばれている事を確認して、  
  run(三角のアイコン) で、Android スマホに、書き込む。  

#### 3. Run  

  [rover_http_server](https://github.com/tosa-no-onchan/rover_http_server) を先に、走らせておいて下さい。  
  IP を、上記 rover_http_server に合わせて、Start / Stop で、操作が、rover_http_server に伝わります。  
  
#### 参照  
[Android スマホを、インターネットのGateWay にする。](https://www.netosa.com/blog/2025/08/android-gateway.html)  

