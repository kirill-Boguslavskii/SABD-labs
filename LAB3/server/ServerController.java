package com.spbpu.sabd.server;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

// контроллер сервера: отвечает на защищённый запрос
@RestController
@RequestMapping("/server")
public class ServerController {

    @GetMapping("/data")
    public String getData() {
        System.out.println("Server: otdayu dannye klientu");
        return "Hello from server (zashchishchyonnoe soedinenie rabotaet)";
    }
}
