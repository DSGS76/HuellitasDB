package com.db.huellitasdb;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Punto de entrada de la API HuellitasDB.
 *
 * @SpringBootApplication activa el escaneo de componentes, la configuración
 * automática y el servidor web embebido. Al iniciar, Spring detecta los
 * controladores, servicios y repositorios ubicados dentro de este paquete.
 */
@SpringBootApplication
public class HuellitasDbApplication {

    public static void main(String[] args) {
        SpringApplication.run(HuellitasDbApplication.class, args);
    }

}
