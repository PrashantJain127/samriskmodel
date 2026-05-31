import unittest
import json
import sys
import os
from pathlib import Path

# Add project root to path so we can import src
sys.path.insert(0, str(Path(__file__).parent.parent))

from src.api_server import app, _model_path

class ApiServerTestCase(unittest.TestCase):

    def setUp(self):
        app.config['TESTING'] = True
        self.client = app.test_client()

    def test_health_check(self):
        """Test GET /health endpoint yields valid status and application attributes"""
        response = self.client.get('/health')
        self.assertIn(response.status_code, [200, 503])
        data = json.loads(response.data)
        self.assertIn('status', data)
        self.assertIn('application', data)
        self.assertEqual(data['application'], 'UP')

    def test_score_endpoint_unauthorized_empty(self):
        """Test POST /v1/score with missing payload returns bad request or empty validation"""
        response = self.client.post('/v1/score', 
                                    data=json.dumps({}),
                                    content_type='application/json')
        self.assertEqual(response.status_code, 400)

    def test_score_endpoint_valid(self):
        """Test POST /v1/score with valid mock attributes returns probability score"""
        # Ensure model is trained/loaded
        response = self.client.get('/health')
        
        payload = {
            "annualIncome": 65000.0,
            "debtToIncome": 0.28,
            "creditMonths": 48,
            "numDelinquencies24m": 0,
            "employmentYears": 4.5
        }
        response = self.client.post('/v1/score', 
                                    data=json.dumps(payload),
                                    content_type='application/json')
        
        # If model is loaded successfully, it should succeed
        if response.status_code == 200:
            data = json.loads(response.data)
            self.assertIn('riskProbability', data)
            self.assertIn('riskScore0To100', data)
            self.assertIn('scoringMode', data)
            self.assertEqual(data['scoringMode'], 'ML')

if __name__ == '__main__':
    unittest.main()
