package com.adap.service;

import com.adap.config.AppProperties;
import com.adap.dto.DetectResult;
import com.adap.dto.VideoDetectResult;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;

import java.util.Map;

/**
 * 调用 Python（YOLO）检测服务的客户端。
 * 约定：POST {url}  form-data(file=图片)  →  {width,height,elapsed_ms,objects:[...]}
 */
@Slf4j
@Component
public class DetectClient {

    private final AppProperties properties;
    private final RestTemplate restTemplate;
    /** 视频抽帧要解码 + 多帧推理，单独给一个更宽松的读超时 */
    private final RestTemplate videoRestTemplate;

    public DetectClient(AppProperties properties) {
        this.properties = properties;
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(3000);
        factory.setReadTimeout(properties.getDetect().getTimeoutMs());
        this.restTemplate = new RestTemplate(factory);

        SimpleClientHttpRequestFactory videoFactory = new SimpleClientHttpRequestFactory();
        videoFactory.setConnectTimeout(3000);
        videoFactory.setReadTimeout(Math.max(properties.getDetect().getTimeoutMs(), 120000));
        this.videoRestTemplate = new RestTemplate(videoFactory);
    }

    /**
     * 提交图片进行推理
     *
     * @param imageBytes 图片字节
     * @param filename   文件名（用于 multipart 头）
     */
    public DetectResult detect(byte[] imageBytes, String filename) {
        MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
        body.add("file", new ByteArrayResource(imageBytes) {
            @Override
            public String getFilename() {
                return filename;
            }
        });

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.MULTIPART_FORM_DATA);
        HttpEntity<MultiValueMap<String, Object>> entity = new HttpEntity<>(body, headers);

        return restTemplate.postForObject(properties.getDetect().getUrl(), entity, DetectResult.class);
    }

    /**
     * 提交视频做抽帧 + 逐帧推理
     *
     * @param videoBytes  视频字节
     * @param filename    文件名（OpenCV 会按后缀判断封装格式）
     * @param maxFrames   最多分析多少帧
     * @param intervalSec 抽帧间隔（秒）
     */
    public VideoDetectResult detectVideo(byte[] videoBytes, String filename, int maxFrames, double intervalSec) {
        MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
        body.add("file", new ByteArrayResource(videoBytes) {
            @Override
            public String getFilename() {
                return filename;
            }
        });
        body.add("frames", String.valueOf(maxFrames));
        body.add("interval", String.valueOf(intervalSec));

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.MULTIPART_FORM_DATA);
        HttpEntity<MultiValueMap<String, Object>> entity = new HttpEntity<>(body, headers);

        String url = properties.getDetect().getUrl().replace("/api/detect", "/api/detect-video");
        return videoRestTemplate.postForObject(url, entity, VideoDetectResult.class);
    }

    /**
     * 检测服务健康状态，供前端提示“检测服务未启动”
     */
    @SuppressWarnings("unchecked")
    public Map<String, Object> health() {
        String url = properties.getDetect().getUrl().replace("/api/detect", "/health");
        try {
            return restTemplate.getForObject(url, Map.class);
        } catch (Exception e) {
            log.warn("检测服务不可用: {}", e.getMessage());
            return null;
        }
    }
}
