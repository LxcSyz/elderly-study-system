import unittest
from audit_git import credential_findings

class GitAuditTest(unittest.TestCase):
    def test_placeholders_and_empty_example_values_are_allowed(self):
        data = b'jwt:\n  secret: ${JWT_SECRET:}\npassword: ""\napi-key: ${API_KEY:}\n'
        self.assertEqual([], credential_findings('application.yml', data))

    def test_plain_yaml_credentials_are_flagged_without_disclosing_values(self):
        value = 'synthetic-password-for-test'
        findings = credential_findings('application.yml', ('password: '+value).encode())
        self.assertEqual('yaml-secret-literal', findings[0]['rule'])
        self.assertNotIn(value, repr(findings))

    def test_literal_api_key_is_detected_in_code_and_not_printed(self):
        value = 'sk-' + 'a' * 32
        findings = credential_findings('example.java', value.encode())
        self.assertEqual('api-key-literal', findings[0]['rule'])
        self.assertNotIn(value, repr(findings))

if __name__ == '__main__': unittest.main()
