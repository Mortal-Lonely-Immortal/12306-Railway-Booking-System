package com.next.model;

import lombok.Builder;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

@Getter
@Setter
@ToString
@Builder
public class TrainUser {
    private Long id;

    private String name;

    private String password;

    private String telephone;

    private String studentId;

    private String mail;

    private Integer status;

    private String realName;

    private String idNumber;

    private Integer verifyStatus;
}