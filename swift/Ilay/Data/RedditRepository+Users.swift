import Foundation

extension RedditRepository {
    /// Unblocks a user (#472): Reddit takes it as dropping them from your "enemy" list, named by your account.
    func unblockUser(_ username: String) async throws {
        // Your own profile has your id with either sign-in (the website's has no /api/v1/me id).
        let name = await app.session.username
        guard let me = try await client.get("/user/\(name)/about")["data"]["id"].str() else { throw AppException("Couldn't read your account") }
        try await client.post("/api/unfriend", [("name", username), ("type", "enemy"), ("container", "t2_\(me)")])
    }
}
