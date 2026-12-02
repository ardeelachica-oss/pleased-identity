package com.pleased.identity.api;

/** Synthetic sample payloads shown in Swagger UI. None of these values exist in any database. */
final class IdentityApiExamples {

    static final String WORKSPACE_ID = "pleased-tech-team";
    static final String APPLICATION_ID = "3f9c2a7e5b1d4c8e9a6f0b2d4e6a8c1f";
    static final String CREDENTIAL_ID = "8b1e4d7a2c5f4e9b8a3d6c0f1e2b5a7d";
    static final String API_KEY = "plsk_8b1e4d7a2c5f4e9b8a3d6c0f1e2b5a7d_kX9vQ2mL7pR4tY8wZ1aB3cD5eF6gH0jK2lM4nP6qS8u";
    static final String CLIENT_SECRET = "kX9vQ2mL7pR4tY8wZ1aB3cD5eF6gH0jK2lM4nP6qS8u";

    static final String REGISTER_APPLICATION_REQUEST = """
            {
              "workspaceId": "pleased-tech-team",
              "name": "zapier"
            }""";

    static final String REGISTER_APPLICATION_RESPONSE = """
            {
              "id": "3f9c2a7e5b1d4c8e9a6f0b2d4e6a8c1f",
              "workspaceId": "pleased-tech-team",
              "name": "zapier"
            }""";

    static final String ISSUE_API_KEY_REQUEST = """
            {
              "type": "API_KEY",
              "scopes": ["ticket.read", "ticket.create"]
            }""";

    static final String ISSUE_OAUTH_CLIENT_REQUEST = """
            {
              "type": "OAUTH_CLIENT_SECRET",
              "scopes": ["ticket.read", "ticket.create"]
            }""";

    static final String ISSUE_API_KEY_RESPONSE = """
            {
              "credentialId": "8b1e4d7a2c5f4e9b8a3d6c0f1e2b5a7d",
              "type": "API_KEY",
              "clientApplicationId": "3f9c2a7e5b1d4c8e9a6f0b2d4e6a8c1f",
              "workspaceId": "pleased-tech-team",
              "scopes": ["ticket.read", "ticket.create"],
              "credential": "plsk_8b1e4d7a2c5f4e9b8a3d6c0f1e2b5a7d_kX9vQ2mL7pR4tY8wZ1aB3cD5eF6gH0jK2lM4nP6qS8u"
            }""";

    static final String ISSUE_OAUTH_CLIENT_RESPONSE = """
            {
              "credentialId": "8b1e4d7a2c5f4e9b8a3d6c0f1e2b5a7d",
              "type": "OAUTH_CLIENT_SECRET",
              "clientApplicationId": "3f9c2a7e5b1d4c8e9a6f0b2d4e6a8c1f",
              "workspaceId": "pleased-tech-team",
              "scopes": ["ticket.read", "ticket.create"],
              "credential": "kX9vQ2mL7pR4tY8wZ1aB3cD5eF6gH0jK2lM4nP6qS8u"
            }""";

    static final String VALIDATE_REQUEST = """
            {
              "credential": "plsk_8b1e4d7a2c5f4e9b8a3d6c0f1e2b5a7d_kX9vQ2mL7pR4tY8wZ1aB3cD5eF6gH0jK2lM4nP6qS8u"
            }""";

    static final String VALIDATE_ACTIVE_RESPONSE = """
            {
              "active": true,
              "workspaceId": "pleased-tech-team",
              "clientApplicationId": "3f9c2a7e5b1d4c8e9a6f0b2d4e6a8c1f",
              "credentialId": "8b1e4d7a2c5f4e9b8a3d6c0f1e2b5a7d",
              "type": "API_KEY",
              "scopes": ["ticket.read", "ticket.create"]
            }""";

    static final String VALIDATE_INACTIVE_RESPONSE = """
            {
              "active": false,
              "workspaceId": null,
              "clientApplicationId": null,
              "credentialId": null,
              "type": null,
              "scopes": []
            }""";

    static final String ERROR_NOT_FOUND = """
            {
              "timestamp": "2026-12-02T09:15:00.000+00:00",
              "status": 404,
              "error": "Not Found",
              "path": "/api/v1/i/client-applications/00000000000000000000000000000000/credentials"
            }""";

    private IdentityApiExamples() {
    }
}
