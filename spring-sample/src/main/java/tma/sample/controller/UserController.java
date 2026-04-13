package tma.sample.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import tma.sample.common.constant.ApiPaths;
import tma.sample.common.response.ApiResponse;
import tma.sample.common.response.ResponseBuilder;
import tma.sample.dto.user.*;
import tma.sample.service.user.UserService;

import java.util.UUID;


@RestController
@RequestMapping(ApiPaths.USER)
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @PostMapping(ApiPaths.SEARCH)
    public ResponseEntity<ApiResponse<UserSearchResponse>> search(@RequestBody UserSearchRequest request) {

        UserSearchResponse response = userService.search(request);

        return ResponseEntity.ok(
                ResponseBuilder.success(response, "Get users success")
        );
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<UpdateUserResponse>> updateUser(
            @PathVariable UUID id,
            @RequestBody UpdateUserRequest request
    ) {
        UpdateUserResponse response = userService.updateUser(id, request);
        return ResponseEntity.ok(
                ResponseBuilder.success(response, "Update user success")
        );
    }

    @PostMapping(value = ApiPaths.IMPORT, consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<ImportUserResponse>> importUsers(
            @RequestPart("file") MultipartFile file
    ) {
        ImportUserResponse response = userService.importUsers(file);
        return ResponseEntity.ok(
                ResponseBuilder.success(response, "Import completed")
        );
    }
}