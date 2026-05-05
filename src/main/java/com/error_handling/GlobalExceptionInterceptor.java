package com.error_handling;

import io.grpc.ForwardingServerCallListener;
import io.grpc.Metadata;
import io.grpc.ServerCall;
import io.grpc.ServerCallHandler;
import io.grpc.ServerInterceptor;
import io.grpc.Status;

public class GlobalExceptionInterceptor implements ServerInterceptor {

    private Status mapStatus(ErrorCode code) {
        switch (code) {
            case USER_NOT_FOUND:
            case EVENT_NOT_FOUND:
                return Status.NOT_FOUND;

            case USER_ALREADY_EXISTS:
            case EVENT_ALREADY_EXISTS:
                return Status.ALREADY_EXISTS;

            default:
                return Status.INTERNAL;
        }
    }

    @Override
    public <ReqT, RespT> ServerCall.Listener<ReqT> interceptCall(
            ServerCall<ReqT, RespT> call,
            Metadata headers,
            ServerCallHandler<ReqT, RespT> next) {

        return new ForwardingServerCallListener.SimpleForwardingServerCallListener<>(
                next.startCall(call, headers)) {

            @Override
            public void onHalfClose() {
                try {
                    super.onHalfClose();
                } catch (ServiceException ex) {
                    Status status = mapStatus(ex.getCode());

                    call.close(
                            status.withDescription(ex.getCode().name() + ": " + ex.getMessage()),
                            new Metadata()
                    );
                } catch (Exception ex) {
                    call.close(
                            Status.INTERNAL.withDescription("INTERNAL_ERROR"),
                            new Metadata()
                    );
                }
            }
        };
    }
}
