package dev.jcasaslopez.classroom.shared.dto;

import dev.jcasaslopez.classroom.shared.enums.RoleName;

public record UserInfo(String email, int idUser, RoleName role) {

}
