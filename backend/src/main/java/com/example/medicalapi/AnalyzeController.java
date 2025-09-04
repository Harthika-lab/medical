package com.example.medicalapi;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.*;

@RestController
public class AnalyzeController {

    @GetMapping("/health")
    public Map<String, String> health() {
        return Collections.singletonMap("status", "ok");
    }

    @PostMapping(value = "/analyze", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> analyze(@RequestParam("file") MultipartFile file) {
        if (file == null || file.isEmpty()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("No file uploaded");
        }

        String filename = StringUtils.cleanPath(Objects.requireNonNull(file.getOriginalFilename()));
        try {
            BufferedImage img = ImageIO.read(file.getInputStream());
            if (img == null) {
                // unable to parse as image
                Map<String, Object> res = new HashMap<>();
                res.put("prediction", "unknown");
                res.put("confidence", 0.0);
                res.put("metadata", Map.of("width", 0, "height", 0, "mean", 0.0));
                res.put("warnings", List.of("Unsupported image format or DICOM not provided in this demo."));
                return ResponseEntity.ok(res);
            }

            int w = img.getWidth();
            int h = img.getHeight();
            // compute mean pixel (average over RGB channels)
            long sum = 0;
            long count = 0;
            double variance = 0.0;
            for (int y=0;y<h;y++){
                for (int x=0;x<w;x++){
                    int rgb = img.getRGB(x,y);
                    int r = (rgb>>16)&0xff;
                    int g = (rgb>>8)&0xff;
                    int b = rgb & 0xff;
                    int lum = (r+g+b)/3;
                    sum += lum;
                    count++;
                }
            }
            double mean = count>0 ? ((double) sum)/count : 0.0;

            // simple heuristic "model"
            String prediction = "normal";
            double confidence = 0.85;
            List<String> warnings = new ArrayList<>();
            if (w < 128 || h < 128) {
                warnings.add("Low resolution – results may be unreliable.");
            }
            // if image very bright
            if (mean > 220) {
                prediction = "artifact";
                confidence = 0.78;
            } else if (mean < 30) {
                prediction = "suspicious";
                confidence = 0.72;
            } else if (Math.random() > 0.96) {
                prediction = "suspicious";
                confidence = 0.60;
            }

            Map<String,Object> meta = new HashMap<>();
            meta.put("width", w);
            meta.put("height", h);
            meta.put("mean", mean);

            Map<String,Object> res = new HashMap<>();
            res.put("prediction", prediction);
            res.put("confidence", confidence);
            res.put("metadata", meta);
            res.put("warnings", warnings);

            return ResponseEntity.ok(res);

        } catch (IOException e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Failed to read image: " + e.getMessage());
        }
    }
}
