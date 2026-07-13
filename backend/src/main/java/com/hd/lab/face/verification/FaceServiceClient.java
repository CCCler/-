package com.hd.lab.face.verification;

import com.hd.lab.common.BusinessException;
import com.hd.lab.common.ErrorCode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.MediaType;
import org.springframework.http.client.MultipartBodyBuilder;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

@Component
public class FaceServiceClient {
    private final RestClient client; private final double threshold;
    public FaceServiceClient(RestClient.Builder builder,@Value("${app.face.service-url}")String url,
                             @Value("${app.face.similarity-threshold}")double threshold,
                             @Value("${app.face.connect-timeout-ms}")int connectTimeoutMs,
                             @Value("${app.face.read-timeout-ms}")int readTimeoutMs){
        SimpleClientHttpRequestFactory requestFactory=new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(connectTimeoutMs);
        requestFactory.setReadTimeout(readTimeoutMs);
        this.client=builder.baseUrl(url).requestFactory(requestFactory).build();
        this.threshold=threshold;
    }
    public FaceServiceResult extract(MultipartFile image){return post("/extract",image,null);}
    public FaceServiceResult verify(MultipartFile image,String referenceEmbedding){return post("/verify",image,referenceEmbedding);}
    public FaceServiceResult verifyLiveness(List<MultipartFile> frames,String referenceEmbedding,String action){
        try{
            MultipartBodyBuilder body=new MultipartBodyBuilder();
            for(int index=0;index<frames.size();index++){
                MultipartFile frame=frames.get(index);byte[] bytes=frame.getBytes();final int number=index;
                body.part("frames",new ByteArrayResource(bytes){@Override public String getFilename(){return "frame-"+number+".jpg";}})
                    .contentType(MediaType.parseMediaType(frame.getContentType()));
            }
            body.part("referenceEmbedding",referenceEmbedding);body.part("threshold",String.valueOf(threshold));body.part("action",action);
            FaceServiceResult result=client.post().uri("/verify-liveness").contentType(MediaType.MULTIPART_FORM_DATA)
                .body(body.build()).retrieve().body(FaceServiceResult.class);
            if(result==null)throw unavailable();return result;
        }catch(IOException|RestClientException ex){throw unavailable();}
    }
    private FaceServiceResult post(String path,MultipartFile image,String embedding){
        try{MultipartBodyBuilder body=new MultipartBodyBuilder();byte[] bytes=image.getBytes();
            body.part("image",new ByteArrayResource(bytes){@Override public String getFilename(){return "face.jpg";}}).contentType(MediaType.parseMediaType(image.getContentType()));
            if(embedding!=null){body.part("referenceEmbedding",embedding);body.part("threshold",String.valueOf(threshold));}
            FaceServiceResult result=client.post().uri(path).contentType(MediaType.MULTIPART_FORM_DATA).body(body.build()).retrieve().body(FaceServiceResult.class);
            if(result==null)throw unavailable();return result;
        }catch(IOException|RestClientException ex){throw unavailable();}
    }
    private BusinessException unavailable(){return new BusinessException(ErrorCode.SERVER_ERROR,"人脸识别服务暂不可用");}
}
