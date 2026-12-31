#include <jni.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <unistd.h>
#include <pthread.h>
#include <android/log.h>

#define LOG_TAG "ClientProxyxNative"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, LOG_TAG, __VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, LOG_TAG, __VA_ARGS__)

extern int hev_socks5_tunnel_main_from_str(const unsigned char *config_str, int tun_fd);
extern void hev_socks5_tunnel_quit(void);

typedef struct {
    int tun_fd;
    char host[128];
    int port;
} tunnel_args_t;

static volatile int g_running = 0;

static void *tunnel_thread(void *arg) {
    tunnel_args_t *args = (tunnel_args_t *)arg;
    char cfg[1024];
    snprintf(cfg, sizeof(cfg),
        "tunnel:\n"
        "  mtu: 1500\n"
        "  multi-queue: false\n"
        "  ipv4: 10.0.0.2\n"
        "socks5:\n"
        "  port: %d\n"
        "  address: %s\n"
        "  udp: udp\n",
        args->port, args->host);

    LOGI("Starting hev-socks5-tunnel -> %s:%d (fd=%d)", args->host, args->port, args->tun_fd);
    int rc = hev_socks5_tunnel_main_from_str((const unsigned char *)cfg, args->tun_fd);
    LOGI("hev-socks5-tunnel exited with code %d", rc);

    if (args->tun_fd >= 0) {
        close(args->tun_fd);
    }
    free(args);
    g_running = 0;
    return NULL;
}

JNIEXPORT void JNICALL
Java_com_graciusil_clientproxyx_ProxyxVpnService_nativeStartTunnel(
    JNIEnv *env, jobject thiz, jint tun_fd, jstring host, jint port) {
    (void)thiz;
    if (g_running) {
        LOGI("Tunnel already running");
        return;
    }
    const char *h = (*env)->GetStringUTFChars(env, host, NULL);
    tunnel_args_t *args = (tunnel_args_t *)calloc(1, sizeof(tunnel_args_t));
    args->tun_fd = tun_fd;
    snprintf(args->host, sizeof(args->host), "%s", (h && h[0]) ? h : "127.0.0.1");
    args->port = port;
    if (h) (*env)->ReleaseStringUTFChars(env, host, h);

    g_running = 1;
    pthread_t t;
    if (pthread_create(&t, NULL, tunnel_thread, args) != 0) {
        LOGE("Failed to spawn tunnel thread");
        if (args->tun_fd >= 0) close(args->tun_fd);
        free(args);
        g_running = 0;
        return;
    }
    pthread_detach(t);
}

JNIEXPORT void JNICALL
Java_com_graciusil_clientproxyx_ProxyxVpnService_nativeStopTunnel(
    JNIEnv *env, jobject thiz) {
    (void)env;
    (void)thiz;
    LOGI("Stopping hev-socks5-tunnel");
    hev_socks5_tunnel_quit();
}
