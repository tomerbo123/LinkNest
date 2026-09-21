# LinkNest

## The communication protocol:

### structure:

LNP\ncode\n{json of the rest of the data}

  **codes sent by the server:**

  * 400: Authorized operation
  * 401: Unauthorized operation

  **codes sent by the client:**
  
  * 101: Connection request
  * 102: New User request
  * 103: User Data request
  * 104: User Password Change request
  * 200: User Fetch Friends List request
