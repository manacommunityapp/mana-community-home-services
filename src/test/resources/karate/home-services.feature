Feature: Home Services microservice admin analytics and booking RBAC

  Background:
    * url baseUrl

  Scenario: Unauthenticated home-services calls fail and admin analytics guards residents
    * configure headers = null
    Given path '/api/v1/home-services/admin/analytics'
    When method GET
    Then match [401, 403] contains responseStatus

    Given path '/api/v1/home-services/admin/analytics'
    And header Authorization = 'Bearer ' + residentToken
    When method GET
    Then status 403

    Given path '/api/v1/home-services/admin/analytics'
    And header Authorization = 'Bearer ' + adminToken
    When method GET
    Then status 200
