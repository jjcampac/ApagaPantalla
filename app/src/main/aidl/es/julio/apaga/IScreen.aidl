package es.julio.apaga;
interface IScreen {
    void destroy() = 16777114;
    void off() = 1;
    void watch() = 2;
    void stopWatch() = 3;
    void setDelay(int seconds) = 4;
}
