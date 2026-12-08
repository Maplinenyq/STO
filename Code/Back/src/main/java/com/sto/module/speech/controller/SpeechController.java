package com.sto.module.speech.controller;

import com.sto.common.api.Result;
import com.sto.module.speech.dto.TranscriptionResponse;
import com.sto.module.speech.service.SpeechService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/speech")
@RequiredArgsConstructor
public class SpeechController {

    private final SpeechService speechService;

    @PostMapping(value = "/transcribe", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Result<TranscriptionResponse> transcribe(@RequestParam("file") MultipartFile file) {
        return Result.ok(new TranscriptionResponse(speechService.transcribe(file)));
    }
}
